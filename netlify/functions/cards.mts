import { GoogleGenAI } from '@google/genai';
import { getUser } from '@netlify/identity';
import { lt, sql } from 'drizzle-orm';
import { db } from '../../db/index.js';
import { aiUsage } from '../../db/schema.js';
import { topics } from '../../web/workspace.mjs';

export const config = { path: '/api/cards', method: 'POST' };
const headers = { 'Cache-Control': 'no-store' };
const error = (message: string, status: number) => Response.json({ error: message }, { status, headers });

export default async (request: Request) => {
  const user = await getUser();
  if (!user) return error('Sign in to generate a card.', 401);
  if (request.headers.get('origin') !== new URL(request.url).origin
    || !request.headers.get('content-type')?.startsWith('application/json')) return error('Invalid request.', 403);
  const raw = await request.text();
  if (raw.length > 1_100_000) return error('Choose an image under 800 KB.', 413);
  const input = await new Response(raw).json().catch(() => null);
  if (!input || !['style', 'learn'].includes(input.kind)) return error('Choose a card type.', 400);
  const { kind, topic, prompt, image } = input;
  if (kind === 'learn' && !topics.includes(topic)) return error('Choose a learning topic.', 400);
  if (kind === 'style' && (typeof prompt !== 'string' || prompt.length > 600 || (!prompt.trim() && !image))) {
    return error('Add a short description or a photo.', 400);
  }
  if (image && (kind !== 'style' || !['image/jpeg', 'image/png', 'image/webp'].includes(image.mimeType)
    || typeof image.data !== 'string' || !/^[A-Za-z0-9+/]+={0,2}$/.test(image.data))) return error('Unsupported image.', 400);

  const usage = await db.insert(aiUsage).values({ userId: user.id, day: new Date().toISOString().slice(0, 10), count: 1 })
    .onConflictDoUpdate({ target: [aiUsage.userId, aiUsage.day], set: { count: sql`${aiUsage.count} + 1` }, setWhere: lt(aiUsage.count, 12) })
    .returning({ count: aiUsage.count });
  if (!usage.length) return error('You’ve used your 12 cards for today. Try again tomorrow.', 429);

  const text = kind === 'learn' ? `Teach a beginner one practical concept about ${topic}. Give a short exercise as the tip.`
    : `Suggest one creative, wearable outfit or color palette based on these notes and optional reference image: ${prompt}. Give one practical styling tip. Do not infer personal traits or identify people.`;
  try {
    const ai = new GoogleGenAI({});
    const parts = image ? [{ text }, { inlineData: { mimeType: image.mimeType, data: image.data } }] : [{ text }];
    const response = await ai.models.generateContent({ model: 'gemini-3.8-flash', contents: [{ role: 'user', parts }], config: {
      responseMimeType: 'application/json',
      responseSchema: { type: 'OBJECT', required: ['title', 'description', 'tip'], properties: {
        title: { type: 'STRING' }, description: { type: 'STRING' }, tip: { type: 'STRING' },
      } },
    } });
    const result = JSON.parse(response.text ?? '{}');
    if (![result.title, result.description, result.tip].every((value) => typeof value === 'string' && value.trim())) throw new Error('Empty card');
    return Response.json({ id: crypto.randomUUID(), kind, title: result.title.slice(0, 120), description: result.description.slice(0, 900), tip: result.tip.slice(0, 450) }, { headers });
  } catch {
    return error('The card studio is unavailable right now. Try again later.', 502);
  }
};
