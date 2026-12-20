export const categories = ['Personal', 'Learning', 'Wellness', 'Creative'];
export const stickers = ['♡', '✧', '⌘', '☼'];
export const topics = ['Coding', 'Design', 'AI', 'Wellness'];
export const starters = [
  { id: 'sample-1', title: 'Plan out my week', category: 'Personal', sticker: '♡', time: '09:00', doneOn: '' },
  { id: 'sample-2', title: 'Practice a little JavaScript', category: 'Learning', sticker: '⌘', time: '11:30', doneOn: '' },
  { id: 'sample-3', title: 'Take a screen break', category: 'Wellness', sticker: '☼', time: '15:00', doneOn: '' },
];

/** @typedef {{ id: string, title: string, category: string, sticker: string, time: string, doneOn: string }} Task */
/** @typedef {{ id: string, kind: 'learn'|'style', title: string, description: string, tip: string }} Card */
/** @returns {{ name: string, tasks: Task[], goal: number, focus: Record<string, number>, activeSince: number|null, activeDay: string, activeDays: string[], saved: Card[] }} */
export function emptyWorkspace() {
  return { name: '', tasks: [], goal: 25, focus: {}, activeSince: null, activeDay: '', activeDays: [], saved: [] };
}

export function localDay(date = new Date()) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

export function streak(days, now = new Date()) {
  const active = new Set(days);
  const cursor = new Date(now);
  if (!active.has(localDay(cursor))) cursor.setDate(cursor.getDate() - 1);
  let count = 0;
  while (active.has(localDay(cursor))) {
    count += 1;
    cursor.setDate(cursor.getDate() - 1);
  }
  return count;
}

export function sessionSeconds(workspace, now = Date.now()) {
  if (workspace.activeSince === null) return 0;
  const remaining = Math.max(0, workspace.goal * 60 - (workspace.focus[workspace.activeDay] ?? 0));
  return Math.min(remaining, Math.max(0, Math.floor((now - workspace.activeSince) / 1000)));
}

export function timeLabel(seconds) {
  return `${String(Math.floor(seconds / 60)).padStart(2, '0')}:${String(seconds % 60).padStart(2, '0')}`;
}
