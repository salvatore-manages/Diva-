import { getUser } from '@netlify/identity';
import { and, eq } from 'drizzle-orm';
import { db } from '../../db/index.js';
import { workspaces } from '../../db/schema.js';
import { categories, emptyWorkspace, stickers } from '../../web/workspace.mjs';

export const config = { path: '/api/workspace' };
const headers = { 'Cache-Control': 'no-store' };
const date = (value: unknown) => typeof value === 'string' && /^\d{4}-\d\d-\d\d$/.test(value);
const text = (value: unknown, max: number) => typeof value === 'string' && value.length <= max;

function valid(data: ReturnType<typeof emptyWorkspace>) {
  return data && text(data.name, 40)
    && Number.isInteger(data.goal) && data.goal >= 5 && data.goal <= 120
    && ((data.activeSince === null && data.activeDay === '') || (Number.isSafeInteger(data.activeSince) && date(data.activeDay)))
    && Array.isArray(data.tasks) && data.tasks.length <= 100 && data.tasks.every((task) => task
      && text(task.id, 60) && text(task.title, 100) && task.title.trim()
      && categories.includes(task.category) && stickers.includes(task.sticker)
      && (task.time === '' || /^(?:[01]\d|2[0-3]):[0-5]\d$/.test(task.time)) && (task.doneOn === '' || date(task.doneOn)))
    && Array.isArray(data.saved) && data.saved.length <= 50 && data.saved.every((card) => card
      && text(card.id, 60) && ['style', 'learn'].includes(card.kind) && text(card.title, 120)
      && text(card.description, 900) && text(card.tip, 450))
    && Array.isArray(data.activeDays) && data.activeDays.length <= 3660 && data.activeDays.every(date)
    && data.focus && typeof data.focus === 'object' && !Array.isArray(data.focus)
    && Object.keys(data.focus).length <= 3660 && Object.entries(data.focus).every(([day, seconds]) =>
      date(day) && Number.isSafeInteger(seconds) && seconds >= 0 && seconds <= 86400);
}

export default async (request: Request) => {
  const user = await getUser();
  if (!user) return Response.json({ error: 'Sign in to open your desk.' }, { status: 401, headers });

  if (request.method === 'GET') {
    const [row] = await db.select().from(workspaces).where(eq(workspaces.userId, user.id)).limit(1);
    return Response.json(row ? { revision: row.revision, data: row.data } : { revision: 0, data: emptyWorkspace() }, { headers });
  }

  if (request.method !== 'PUT') return new Response(null, { status: 405, headers: { ...headers, Allow: 'GET, PUT' } });
  if (request.headers.get('origin') !== new URL(request.url).origin
    || !request.headers.get('content-type')?.startsWith('application/json')) {
    return Response.json({ error: 'Invalid request origin or content type.' }, { status: 403, headers });
  }

  const raw = await request.text();
  if (raw.length > 150_000) return Response.json({ error: 'Your desk has reached its storage limit.' }, { status: 413, headers });
  const payload = await new Response(raw).json().catch(() => null);
  if (!payload || !Number.isInteger(payload.revision) || payload.revision < 0 || !valid(payload.data)) {
    return Response.json({ error: 'Some desk changes could not be saved.' }, { status: 400, headers });
  }

  const { revision, data } = payload;
  const rows = revision === 0
    ? await db.insert(workspaces).values({ userId: user.id, revision: 1, data }).onConflictDoNothing().returning()
    : await db.update(workspaces).set({ revision: revision + 1, data })
      .where(and(eq(workspaces.userId, user.id), eq(workspaces.revision, revision))).returning();
  if (!rows.length) return Response.json({ error: 'Your desk changed in another tab. Reload before trying again.' }, { status: 409, headers });
  return Response.json({ revision: rows[0].revision, data: rows[0].data }, { headers });
};
