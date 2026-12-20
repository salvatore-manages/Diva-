import assert from 'node:assert/strict';
import { test } from 'node:test';
import { emptyWorkspace, localDay, sessionSeconds, streak, timeLabel } from './workspace.mjs';

test('streak stays active until a whole day is missed', () => {
  const day = new Date(2026, 0, 1, 12);
  assert.equal(localDay(day), '2026-01-01');
  assert.equal(streak(['2025-12-30', '2025-12-31'], day), 2);
  assert.equal(streak(['2025-12-29', '2026-01-01'], day), 1);
  assert.equal(streak(['2025-12-30'], day), 0);
});

test('focus time is capped at the remaining daily goal', () => {
  const data = { ...emptyWorkspace(), activeSince: 1000, activeDay: '2026-01-01', focus: { '2026-01-01': 1450 } };
  assert.equal(sessionSeconds(data, 500), 0);
  assert.equal(sessionSeconds(data, 21_000), 20);
  assert.equal(sessionSeconds(data, 101_000), 50);
  assert.equal(sessionSeconds(emptyWorkspace(), 101_000), 0);
  assert.equal(timeLabel(65), '01:05');
});
