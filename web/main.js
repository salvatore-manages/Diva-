import { acceptInvite, getUser, handleAuthCallback, login, logout, requestPasswordRecovery, signup, updateUser } from '@netlify/identity';
import { categories, emptyWorkspace, localDay, sessionSeconds, starters, stickers, streak, timeLabel, topics } from './workspace.mjs';
import './styles.css';

const app = document.querySelector('#app');
const modal = document.querySelector('#modal');
const notice = document.querySelector('#notice');
const paths = {
  home: '<path d="m3 10 9-7 9 7v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1Z"/><path d="M9 21v-7h6v7"/>',
  tasks: '<rect x="4" y="4" width="16" height="16" rx="3"/><path d="m8 12 3 3 5-6"/>',
  focus: '<path d="m8 6-6 6 6 6m8-12 6 6-6 6m-2-15-4 18"/>',
  style: '<path d="m12 2 2.6 7.4L22 12l-7.4 2.6L12 22l-2.6-7.4L2 12l7.4-2.6Z"/>',
  profile: '<circle cx="12" cy="8" r="3.5"/><path d="M4 21v-2a5 5 0 0 1 5-5h6a5 5 0 0 1 5 5v2"/>',
  arrow: '<path d="M4 12h15m-6-6 6 6-6 6"/>',
  up: '<path d="M6 18 18 6M8 6h10v10"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  play: '<path d="m9 5 11 7-11 7Z"/>',
  pause: '<path d="M9 5v14m6-14v14"/>',
  clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l4 2"/>',
  heart: '<path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0l-1 1-1-1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.6a5.5 5.5 0 0 0 0-7.8Z"/>',
  music: '<path d="M9 18V5l12-2v13M9 9l12-2"/><ellipse cx="6" cy="18" rx="3" ry="2"/><ellipse cx="18" cy="16" rx="3" ry="2"/>',
  close: '<path d="m6 6 12 12M18 6 6 18"/>',
  trash: '<path d="M4 7h16m-10-3h4m4 3-1 13H7L6 7m4 4v5m4-5v5"/>',
  book: '<path d="M4 5h6a2 2 0 0 1 2 2v14a3 3 0 0 0-3-3H4Zm16 0h-6a2 2 0 0 0-2 2v14a3 3 0 0 1 3-3h5Z"/>',
};
const icon = (name, size = 19) => `<svg aria-hidden="true" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round">${paths[name]}</svg>`;
const escape = (value = '') => String(value).replace(/[&<>"']/g, (char) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char]);
const tabs = { home: 'My desk', tasks: 'Sticker tasks', focus: 'Focus room', style: 'Style lab', profile: 'My profile' };
const readTab = () => Object.hasOwn(tabs, location.hash.slice(1)) ? location.hash.slice(1) : 'home';
const asset = (filename) => `${import.meta.env.BASE_URL}assets/aistudio/${filename}`;
const star = asset('fcc80d7225c1bb749adddc3c90af320c_2bf35737.jpg');
const fashion = asset('2e1981a5fc18611b17b129b494e32a0a_c79d4879.jpg');
const inspiration = [
  ['Chrome accents', star],
  ['Thrifted romance', asset('cc8cc55a4c950e3526a80b89f30703d9_2dd3c94d.jpg')],
  ['Retro editorial', asset('8dbaa9e82159552e71bdc2439ce18a4c_6888d676.jpg')],
];

let page = readTab();
let user = null;
let workspace = emptyWorkspace();
let revision = 0;
let loading = true;
let deskError = '';
let saving = false;
let card = null;
let authMode = 'login';
let inviteToken;
let noticeTimer;
let audio;
let audioLoop;
let musicOn = false;

function toast(message) {
  clearTimeout(noticeTimer);
  notice.textContent = message;
  noticeTimer = setTimeout(() => { notice.textContent = ''; }, 5000);
}

async function api(path, method = 'GET', payload) {
  const response = await fetch(path, { method, ...(payload ? { headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload) } : {}) });
  const result = await response.json().catch(() => null);
  if (!response.ok || !result) throw new Error(result?.error || 'Couldn’t connect. Try again in a moment.');
  return result;
}

async function loadDesk() {
  const userId = user?.id;
  deskError = '';
  loading = Boolean(user);
  render();
  if (user) {
    try {
      const saved = await api('/api/workspace');
      if (user?.id === userId) ({ data: workspace, revision } = saved);
    } catch (problem) { if (user?.id === userId) deskError = problem.message; }
    finally { loading = false; render(); }
  }
}

async function change(edit, message) {
  if (!user) { account('login'); return false; }
  if (loading || saving || deskError) return false;
  const userId = user.id;
  const next = structuredClone(workspace);
  edit(next);
  saving = true;
  try {
    const saved = await api('/api/workspace', 'PUT', { data: next, revision });
    if (user?.id !== userId) return false;
    ({ data: workspace, revision } = saved);
    if (message) toast(message);
    render();
    return true;
  } catch (problem) {
    toast(problem.message);
    return false;
  } finally { saving = false; }
}

function windowTitle(label, symbol) {
  return `<div class="window-bar"><span>${icon(symbol, 15)} ${label}</span><span class="window-controls" aria-hidden="true">— &nbsp; □</span></div>`;
}

function button(label, action, symbol = 'arrow', className = 'button') {
  return `<button type="button" class="${className}" data-action="${action}">${icon(symbol, 17)} ${label}</button>`;
}

function taskRows(tasks) {
  if (!tasks.length) return '<p class="empty-state">A little blank space. Add a sticker for the next thing you want to do.</p>';
  return `<ul class="task-list">${tasks.map((task) => `<li class="task ${task.doneOn ? 'done' : ''}">
    <button type="button" aria-label="${task.doneOn ? 'Uncheck' : 'Complete'} ${escape(task.title)}" class="task-check" data-action="toggle" data-id="${escape(task.id)}">${task.doneOn ? '✓' : escape(task.sticker)}</button>
    <div><strong>${escape(task.title)}</strong><div class="task-meta">${escape(task.category)}${task.time ? `  ·  ${escape(task.time)}` : ''}</div></div>
    ${page === 'tasks' && user ? `<button type="button" class="icon-button" data-action="delete" data-id="${escape(task.id)}" aria-label="Delete ${escape(task.title)}">${icon('trash', 17)}</button>` : ''}
  </li>`).join('')}</ul>`;
}

function home() {
  const name = workspace.name || user?.name || 'bestie';
  const tasks = user ? workspace.tasks : starters;
  const done = tasks.filter((task) => task.doneOn === localDay()).length;
  const focus = Math.floor((workspace.focus[localDay()] ?? 0) / 60);
  const dateText = new Intl.DateTimeFormat('en', { weekday: 'long', month: 'short', day: 'numeric' }).format(new Date());
  return `<section class="hero window">
    ${windowTitle('WELCOME.EXE', 'style')}
    <div class="hero-inner">
      <div class="hero-copy"><p class="kicker"><span></span> ${dateText} <span class="hero-divider">/</span> SYSTEM ONLINE</p>
        <h1>Hey, ${escape(name)}<span>.</span></h1><p class="hero-description">A little more focus, a little more flair.<br>Your day, designed by you.</p>
        ${button('Add a sticker', 'add', 'plus', 'button primary')}</div>
      <div class="hero-art" aria-hidden="true"><span class="orbit orbit-one"></span><span class="orbit orbit-two"></span><img src="${star}" alt="" fetchpriority="high"><span class="glint glint-one">✦</span><span class="glint glint-two">✧</span><span class="glint glint-three">✦</span><span class="hero-label">MAIN CHARACTER<br>MODE: ON</span></div>
    </div>
  </section>
  <div class="section-heading"><div><p class="kicker">01 / DAILY CHECK-IN</p><h2>Today’s desk</h2></div>${!user ? '<span class="badge">GUEST PREVIEW</span>' : ''}</div>
  <div class="stats">
    ${stat('heart', 'Day streak', streak(workspace.activeDays), 'Keep showing up', 'pink')}
    ${stat('tasks', 'Stickers done', `${done}/${tasks.length}`, 'Small wins count', 'mint')}
    ${stat('clock', 'Minutes focused', `${focus}m`, 'Time for what matters', 'blue')}
  </div>
  <div class="desk-grid">
    <section class="window tasks-panel">${windowTitle('STICKERS.TODO', 'tasks')}<div class="panel-content"><div class="panel-heading"><h3>Sticker tasks</h3><a class="text-link" href="#tasks">View all ${icon('arrow', 15)}</a></div>${taskRows(tasks.slice(0, 3))}</div></section>
    <section class="window focus-panel">${windowTitle('FOCUS.EXE', 'focus')}<div class="panel-content"><p class="kicker">THE LOCK-IN ROOM</p><h3>Make time<br>for focus.</h3><p>One timer. One thing at a time.</p><a class="button pale" href="#focus">${icon('play', 15)} Open timer</a></div><span class="focus-decoration" aria-hidden="true">✳</span></section>
  </div>
  <div class="desk-grid extras">
    <section class="window">${windowTitle('LEARN_THIS.AI', 'book')}<div class="panel-content"><h3>A little brain food.</h3><p>Get a bite-sized lesson and one thing to try.</p>${button('Pick a topic', 'learn', 'style')}</div></section>
    <section class="window">${windowTitle('STYLE.LAB', 'style')}<div class="panel-content"><h3>Find your next look.</h3><p>Bring a mood, a photo, or just a hunch.</p><a class="button" href="#style">${icon('up', 16)} Visit style lab</a></div></section>
  </div>${card?.kind === 'learn' ? cardView(card) : ''}`;
}

function stat(symbol, label, value, detail, tone) {
  return `<div class="stat"><div class="stat-icon ${tone}">${icon(symbol)}</div><div><p>${label}</p><strong>${value}</strong><small>${detail}</small></div></div>`;
}

function sectionIntro(kicker, heading, description) {
  return `<header class="page-heading"><p class="kicker">${kicker}</p><h1>${heading}<span>.</span></h1><p>${description}</p></header>`;
}

function taskPage() {
  return `${sectionIntro('02 / THE TO-DO STACK', 'Sticker tasks', 'Big plans, tiny wins. Give each one a sticker.')}
    <section class="window">${windowTitle('STICKERS.TODO', 'tasks')}<div class="panel-content"><div class="panel-heading"><h3>Your stickers</h3>${button('Add a sticker', 'add', 'plus', 'button primary')}</div>${taskRows(user ? workspace.tasks : starters)}</div></section>`;
}

function focusPage() {
  return `${sectionIntro('03 / THE LOCK-IN ROOM', 'Focus room', 'Give one thing your full attention for a little while.')}
    <section class="window timer-panel">${windowTitle('FOCUS.EXE', 'focus')}<div class="panel-content timer-body"><p class="kicker">DAILY FOCUS GOAL / ${workspace.goal} MIN</p><p class="timer" id="timer">${timeLabel(remaining())}</p><p id="timer-info">${workspace.activeSince !== null ? 'Session in progress' : 'Ready when you are'}</p><div class="button-row">
    ${button(workspace.activeSince !== null ? 'Pause & log' : remaining() ? 'Start focus' : 'Goal reached', 'timer', workspace.activeSince !== null ? 'pause' : 'play', 'button primary')}
    ${button('Change goal', 'goal', 'clock')}</div></div></section>`;
}

function stylePage() {
  return `${sectionIntro('04 / THE DIGITAL FITTING ROOM', 'Style lab', 'Collect inspiration, remix the pieces, and make it yours.')}
    <div class="desk-grid"><section class="window">${windowTitle('STYLE.LAB', 'style')}<form class="panel-content form" id="style-form"><h3>Build a look</h3><label>What are you feeling?<textarea name="prompt" maxlength="600" rows="4" placeholder="A thrifted denim jacket, silver accessories, and a little Y2K…"></textarea></label><label>Reference photo <small>(optional, under 800 KB)</small><input name="image" type="file" accept="image/jpeg,image/png,image/webp"></label><small>Photos are sent to the AI service to generate a suggestion and aren’t saved to your desk.</small><p class="form-message" role="status"></p><button class="button primary">${icon('style', 17)} Generate a look</button></form></section>
    <section class="window style-poster">${windowTitle('INSPIRATION.JPG', 'style')}<img src="${fashion}" alt="Retro computer button labeled Fashion"><div class="panel-content"><p class="kicker">THE MOODBOARD</p><h3>Dress like yourself.</h3></div></section></div>
    ${card?.kind === 'style' ? cardView(card) : ''}
    <div class="section-heading"><div><p class="kicker">THE PINBOARD</p><h2>Style references</h2></div></div><div class="stats swatches">${inspiration.map(([label, image]) => `<figure><img src="${image}" alt="" loading="lazy"><figcaption>${label}</figcaption></figure>`).join('')}</div>`;
}

function cardView(item, saved = false) {
  return `<article class="window ai-card">${windowTitle(item.kind === 'style' ? 'STYLE.LAB' : 'LEARN_THIS.AI', 'style')}<div class="panel-content"><h3>${escape(item.title)}</h3><p>${escape(item.description)}</p><p class="card-tip"><strong>Try this:</strong> ${escape(item.tip)}</p>${saved ? `<button type="button" class="button" data-action="remove-card" data-id="${escape(item.id)}">${icon('trash', 17)} Remove</button>` : workspace.saved.some((savedCard) => savedCard.id === item.id) ? '<span class="badge">SAVED</span>' : button('Save card', 'save-card', 'heart')}</div></article>`;
}

function profilePage() {
  return `${sectionIntro('05 / YOUR SETTINGS', 'My profile', 'Make this corner of the internet feel like you.')}
    <section class="window">${windowTitle('PROFILE.SYS', 'profile')}<div class="panel-content"><h3>${user ? escape(workspace.name || user.name || 'Bestie') : 'Your desk, your way'}</h3><p>${user ? escape(user.email) : 'Sign in to save your stickers, focus time, and favorite cards across devices.'}</p><div class="button-row">${user ? `${button('Edit display name', 'name', 'profile')}${button('Sign out', 'logout', 'arrow')}` : button('Sign in', 'login', 'profile', 'button primary')}</div></div></section>
    <div class="section-heading"><div><p class="kicker">THE GOOD STUFF</p><h2>Saved cards</h2></div></div>${workspace.saved.length ? workspace.saved.map((item) => cardView(item, true)).join('') : '<p class="empty-state window">Your saved style and learning cards appear here.</p>'}`;
}

function render() {
  const screens = { home, tasks: taskPage, focus: focusPage, style: stylePage, profile: profilePage };
  app.innerHTML = `
    <aside class="sidebar">
      <a class="brand" href="#home" aria-label="Diva OS home"><span class="brand-icon">✦</span><span>DIVA<span class="brand-os">.OS</span><small>PERSONAL DESKTOP</small></span></a>
      <p class="sidebar-label">WORKSPACE</p><nav aria-label="Workspace">${Object.entries(tabs).map(([key, label]) => `<a href="#${key}" class="nav-link${page === key ? ' active' : ''}" ${page === key ? 'aria-current="page"' : ''}>${icon(key)} <span>${label}</span>${page === key ? '<span class="nav-dot"></span>' : ''}</a>`).join('')}</nav>
      <div class="sidebar-bottom"><div class="player"><p class="kicker">${icon('music', 13)} DIVA.WAV</p><div class="player-main"><div><strong>Desktop radio</strong><small>8-bit daydream</small></div><button class="player-button" data-action="music" aria-label="${musicOn ? 'Pause' : 'Play'} theme music">${icon(musicOn ? 'pause' : 'play', 16)}</button></div></div><p class="version">✦ &nbsp; DIVA OS / WEB EDITION</p></div>
    </aside>
    <div class="desktop"><header class="topbar"><div class="breadcrumb">Workspace <span>/</span> <strong>${tabs[page]}</strong></div><div class="top-actions"><span class="online"><i></i> ONLINE</span>${user ? '<a href="#profile" class="button top-login">'+icon('profile',16)+' My account</a>' : button('Sign in', 'login', 'profile', 'button top-login')}</div></header>
    <main id="content" tabindex="-1">${loading ? '<div class="window load-state" role="status">Opening your desk…</div>' : deskError ? `<div class="window load-state" role="alert"><p>${escape(deskError)}</p><div class="button-row">${button('Retry', 'retry')}${button('Sign out', 'logout')}</div></div>` : screens[page]()}
    <footer>BUILT FOR LITTLE WINS <span>✦</span> DIVA OS</footer></main></div>`;
  document.title = `${tabs[page]} · DIVA OS`;
}

function openForm(title, content, submitLabel, kind) {
  modal.innerHTML = `<div class="window-bar"><span>${icon('style', 15)} DIVA.OS</span><button type="button" class="icon-button dialog-close" data-action="close" aria-label="Close dialog">${icon('close', 17)}</button></div><form class="panel-content form" id="dialog-form" data-kind="${kind}"><h2 id="dialog-title">${title}</h2>${content}<p class="form-message" role="status"></p><button class="button primary" type="submit">${submitLabel}</button></form>`;
  modal.setAttribute('aria-labelledby', 'dialog-title');
  if (!modal.open) modal.showModal();
  modal.querySelector('input, select, textarea')?.focus();
}

function account(mode) {
  authMode = mode;
  if (['recovery', 'invite'].includes(mode)) {
    openForm('Set your password', '<label>New password<input type="password" name="password" minlength="8" autocomplete="new-password" required></label>', 'Set password', 'account');
    return;
  }
  const register = mode === 'signup';
  const recover = mode === 'forgot';
  openForm(register ? 'Create your desk' : recover ? 'Reset your password' : 'Welcome back',
    `${register ? '<label>Display name<input name="name" maxlength="40" autocomplete="nickname" required></label>' : ''}<label>Email<input type="email" name="email" autocomplete="email" required></label>
    ${recover ? '' : `<label>Password<input type="password" name="password" autocomplete="${register ? 'new-password' : 'current-password'}" ${register ? 'minlength="8"' : ''} required></label>`}
    <div class="form-links">${register || recover ? '<button type="button" class="text-link" data-action="login">Back to sign in</button>' : '<button type="button" class="text-link" data-action="signup">Create an account</button><button type="button" class="text-link" data-action="forgot">Forgot password?</button>'}</div>`,
    register ? 'Create account' : recover ? 'Send reset link' : 'Sign in', 'account');
}

function remaining() {
  const day = workspace.activeSince !== null ? workspace.activeDay : localDay();
  return Math.max(0, workspace.goal * 60 - (workspace.focus[day] ?? 0) - sessionSeconds(workspace));
}

function markActive(data, day) {
  if (!data.activeDays.includes(day)) data.activeDays = [...data.activeDays, day].sort().slice(-3660);
}

function finish(data, automatic) {
  const elapsed = sessionSeconds(data);
  const day = data.activeDay;
  data.focus[day] = (data.focus[day] ?? 0) + elapsed;
  if (elapsed >= 60 || automatic) markActive(data, day);
  data.activeSince = null;
  data.activeDay = '';
}

async function playMusic() {
  if (musicOn) { clearInterval(audioLoop); await audio.suspend(); musicOn = false; render(); return; }
  if (!window.AudioContext) { toast('Theme music isn’t supported on this browser.'); return; }
  try {
    audio ??= new AudioContext();
    await audio.resume();
    const sequence = [60, 64, 67, 71, 69, 67, 64, 62, 57, 60, 64, 67, 65, 64, 62, 55];
    const loop = () => {
      sequence.forEach((note, index) => {
        const start = audio.currentTime + index * .23;
        const oscillator = audio.createOscillator();
        const gain = audio.createGain();
        oscillator.type = 'triangle';
        oscillator.frequency.value = 440 * 2 ** ((note - 69) / 12);
        gain.gain.setValueAtTime(.045, start);
        gain.gain.exponentialRampToValueAtTime(.001, start + .22);
        oscillator.connect(gain).connect(audio.destination);
        oscillator.start(start);
        oscillator.stop(start + .23);
      });
    };
    loop();
    audioLoop = setInterval(loop, 3680);
    musicOn = true;
    render();
  } catch { toast('Couldn’t start theme music.'); }
}

document.addEventListener('click', async (event) => {
  const target = event.target.closest('[data-action]');
  if (!target) return;
  const { action, id } = target.dataset;
  if (['login', 'signup', 'forgot'].includes(action)) { account(action); return; }
  if (action === 'close') { modal.close(); return; }
  if (action === 'music') { await playMusic(); return; }
  if (action === 'retry') { await loadDesk(); return; }
  if (!user) { account('login'); return; }
  if (action === 'logout') {
    try { await logout(); user = null; workspace = emptyWorkspace(); revision = 0; card = null; await loadDesk(); toast('Signed out.'); }
    catch { toast('Couldn’t sign out. Try again.'); }
  }
  if (action === 'add') {
    if (workspace.tasks.length >= 100) { toast('Remove a sticker before adding another.'); return; }
    openForm('Add a sticker', `<label>Task<input name="title" maxlength="100" required placeholder="One little thing…"></label><div class="form-columns"><label>Category<select name="category">${categories.map((item) => `<option>${item}</option>`).join('')}</select></label><label>Sticker<select name="sticker">${stickers.map((item) => `<option>${item}</option>`).join('')}</select></label></div><label>Time (optional)<input name="time" type="time"></label>`, 'Save sticker', 'task');
  }
  if (action === 'toggle') await change((data) => {
    const task = data.tasks.find((item) => item.id === id);
    if (!task) return;
    task.doneOn = task.doneOn ? '' : localDay();
    if (task.doneOn) markActive(data, task.doneOn);
  });
  if (action === 'delete') await change((data) => { data.tasks = data.tasks.filter((item) => item.id !== id); }, 'Sticker removed.');
  if (action === 'goal') openForm('Change focus goal', `<label>Minutes per day<input name="minutes" type="number" min="5" max="120" value="${workspace.goal}" required></label>`, 'Save goal', 'goal');
  if (action === 'name') openForm('Edit display name', `<label>Display name<input name="name" maxlength="40" value="${escape(workspace.name || user.name || '')}" required></label>`, 'Save name', 'name');
  if (action === 'timer') {
    if (workspace.activeSince !== null) await change((data) => finish(data, !remaining()), 'Focus time logged.');
    else if (remaining()) await change((data) => { data.activeSince = Date.now(); data.activeDay = localDay(); });
    else toast('Today’s goal is complete. You can change it to keep going.');
  }
  if (action === 'learn') openForm('Pick a learning topic', `<label>Topic<select name="topic">${topics.map((topic) => `<option>${topic}</option>`).join('')}</select></label>`, 'Generate a lesson', 'learn');
  if (action === 'save-card' && card && !workspace.saved.some((item) => item.id === card.id)) {
    if (workspace.saved.length >= 50) { toast('Remove a saved card before adding another.'); return; }
    await change((data) => { data.saved.unshift(card); }, 'Card saved to your profile.');
  }
  if (action === 'remove-card') await change((data) => { data.saved = data.saved.filter((item) => item.id !== id); }, 'Card removed.');
});

function showCard(result) {
  card = result;
  render();
  document.querySelector('.ai-card')?.scrollIntoView({ block: 'nearest' });
}

document.addEventListener('submit', async (event) => {
  const form = event.target;
  if (!['dialog-form', 'style-form'].includes(form.id)) return;
  event.preventDefault();
  const fields = new FormData(form);
  const submit = form.querySelector('[type="submit"], button:not([type])');
  const message = form.querySelector('.form-message');
  const value = (key) => String(fields.get(key) ?? '').trim();
  submit.disabled = true;
  message.textContent = '';
  try {
    if (form.id === 'style-form') {
      if (!user) { account('login'); return; }
      const file = fields.get('image');
      if (!value('prompt') && !file?.size) throw new Error('Add a description or reference photo.');
      let image;
      if (file?.size) {
        if (file.size > 800_000 || !['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) throw new Error('Choose a JPG, PNG, or WebP under 800 KB.');
        const encoded = await new Promise((resolve, reject) => {
          const reader = new FileReader();
          reader.onload = () => resolve(String(reader.result).split(',')[1]);
          reader.onerror = () => reject(new Error('Couldn’t read the photo.'));
          reader.readAsDataURL(file);
        });
        image = { mimeType: file.type, data: encoded };
      }
      message.textContent = 'Putting together your look…';
      showCard(await api('/api/cards', 'POST', { kind: 'style', prompt: value('prompt'), image }));
      return;
    }
    const { kind } = form.dataset;
    if (kind === 'account') {
      const password = String(fields.get('password') ?? '');
      if (authMode === 'signup') {
        await signup(value('email'), password, { full_name: value('name') });
        user = await getUser();
        if (!user) { account('login'); toast('Check your email to confirm your new account.'); return; }
      } else if (authMode === 'forgot') {
        await requestPasswordRecovery(value('email'));
        account('login'); toast('Check your email for a password reset link.'); return;
      } else if (authMode === 'recovery') { user = await updateUser({ password }); }
      else if (authMode === 'invite') { user = await acceptInvite(inviteToken, password); inviteToken = undefined; }
      else { user = await login(value('email'), password); }
      modal.close();
      await loadDesk();
      return;
    }
    if (kind === 'learn') {
      message.textContent = 'Writing your lesson…';
      showCard(await api('/api/cards', 'POST', { kind: 'learn', topic: value('topic') }));
      modal.close();
      return;
    }
    if (kind === 'task' && !value('title')) throw new Error('Enter a task name.');
    if (kind === 'name' && !value('name')) throw new Error('Enter a display name.');
    const ok = await change((data) => {
      if (kind === 'task') data.tasks.push({ id: crypto.randomUUID(), title: value('title'), category: value('category'), sticker: value('sticker'), time: value('time'), doneOn: '' });
      if (kind === 'goal') {
        if (data.activeSince !== null) finish(data, !remaining());
        data.goal = Number(value('minutes'));
      }
      if (kind === 'name') data.name = value('name');
    }, kind === 'task' ? 'Sticker added.' : 'Changes saved.');
    if (ok) modal.close();
  } catch (problem) { message.textContent = problem.message || 'Something went wrong. Please try again.'; }
  finally { submit.disabled = false; }
});

window.addEventListener('hashchange', () => { page = readTab(); render(); window.scrollTo(0, 0); });
setInterval(() => {
  if (workspace.activeSince === null) return;
  const timer = document.querySelector('#timer');
  if (timer) timer.textContent = timeLabel(remaining());
  const info = document.querySelector('#timer-info');
  if (info && !remaining()) info.textContent = 'Time’s up! Pause and log your session.';
}, 1000);

render();
try {
  const callback = await handleAuthCallback();
  if (callback?.type === 'invite') { inviteToken = callback.token; account('invite'); }
  if (callback?.type === 'recovery') account('recovery');
  user = await getUser();
} catch { toast('Couldn’t open the sign-in link. Try signing in again.'); }
await loadDesk();
