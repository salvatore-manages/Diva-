import { integer, jsonb, pgTable, primaryKey, text } from 'drizzle-orm/pg-core';

export const workspaces = pgTable('diva_workspaces', {
  userId: text('user_id').primaryKey(),
  revision: integer('revision').notNull(),
  data: jsonb('data').notNull(),
});

export const aiUsage = pgTable('diva_ai_usage', {
  userId: text('user_id').notNull(),
  day: text('day').notNull(),
  count: integer('count').notNull(),
}, (table) => [primaryKey({ columns: [table.userId, table.day] })]);
