const $ = (id) => document.getElementById(id);
const api = window.kaname;
let state = null;
let busy = false;

function el(tag, props = {}, ...children) {
  const node = Object.assign(document.createElement(tag), props);
  node.append(...children);
  return node;
}

const PROFILES = [
  { id: 'schwach', name: 'Schwacher PC', text: 'Holt das Letzte heraus: sehr kurze Sicht, ferne Namen und Cosmetics werden ausgeblendet.' },
  { id: 'max', name: 'Max FPS', text: 'Alles auf Tempo: kurze Sicht, kaum Partikel, keine Animationen.' },
  { id: 'smooth', name: 'Smooth', text: 'Viele FPS und trotzdem ein sauberes, weiches Bild. Gut für PvP.' },
  { id: 'schoen', name: 'Schön', text: 'Weite Sicht, Schatten und Wolken. Kostet FPS.' }
];

/* ---------- Seiten und Meldungen ---------- */
function go(tab) {
  document.body.dataset.tab = tab;
  document.querySelectorAll('section').forEach((s) => s.classList.toggle('active', s.id === tab));
  document.querySelectorAll('nav button').forEach((b) => b.classList.toggle('active', b.dataset.go === (tab === 'owner' ? 'online' : tab)));
  message();
  if (tab === 'online') {
    unread = 0;
    if (state) renderOnline();
    $('chat').scrollTop = $('chat').scrollHeight;
  }
  if (tab === 'login' && !busy) call('state');
}

function message(text = '', error = false, action) {
  const box = document.querySelector('section.active .message');
  document.querySelectorAll('.message').forEach((m) => m.replaceChildren());
  if (!box) return;
  box.className = 'message' + (error ? ' error' : '');
  box.append(text);
  if (action) box.append(el('button', { textContent: action.label, onclick: action.run }));
  localize(box);
}

/* ---------- Design ---------- */
let layer = 0;
function applyTheme(id) {
  if (document.body.dataset.applied === id) return;
  document.body.dataset.theme = document.body.dataset.applied = id;
  const layers = $('art').children;
  layer = 1 - layer;
  layers[layer].style.backgroundImage = `url(art/${id}.jpg)`;
  layers[layer].className = 'on';
  layers[1 - layer].className = '';
}

function particles() {
  const canvas = $('particles');
  const ctx = canvas.getContext('2d');
  if (matchMedia('(prefers-reduced-motion:reduce)').matches) return;
  const items = Array.from({ length: 80 }, () => ({ x: Math.random(), y: Math.random(), v: 0.6 + Math.random() * 0.8, s: 0.6 + Math.random() }));
  const frame = (ms) => {
    requestAnimationFrame(frame);
    // Während Minecraft läuft, bekommt das Spiel die ganze Leistung.
    if (document.hidden || document.body.dataset.tab !== 'home' || (state && state.running)) return;
    const w = (canvas.width = innerWidth), h = (canvas.height = innerHeight), t = ms / 1000;
    const theme = THEMES.find((x) => x.id === document.body.dataset.theme);
    ctx.fillStyle = ctx.strokeStyle = theme.color;
    items.slice(0, theme.particle === 'rain' ? 80 : 26).forEach((p, i) => {
      if (theme.particle === 'rain') {
        const k = (p.y + t * p.v * 1.2) % 1, y = k * (h + 90) - 60, x = p.x * (w + 120) - k * 110, len = 20 + p.s * 18;
        ctx.globalAlpha = 0.28;
        ctx.beginPath();
        ctx.moveTo(x, y);
        ctx.lineTo(x - len * 0.2, y + len);
        ctx.stroke();
        return;
      }
      const k = (p.y + t * p.v * 0.045) % 1;
      ctx.save();
      ctx.globalAlpha = 0.85;
      ctx.translate(((p.x - k * 0.35 + 1) % 1) * (w + 40) - 20 + Math.sin(t * p.v + i) * 18, k * (h + 40) - 20);
      ctx.rotate(t * p.v * 0.8 + i);
      ctx.scale(1, 0.4 + 0.6 * Math.abs(Math.cos(t * p.v + i * 2)));
      ctx.beginPath();
      const a = 6 * p.s;
      ctx.moveTo(-a, 0);
      ctx.quadraticCurveTo(0, -a * 0.9, a, 0);
      ctx.quadraticCurveTo(0, a * 0.9, -a, 0);
      ctx.fill();
      ctx.restore();
    });
  };
  requestAnimationFrame(frame);
  addEventListener('mousemove', (e) => {
    document.body.style.setProperty('--mx', `${(0.5 - e.clientX / innerWidth) * 14}px`);
    document.body.style.setProperty('--my', `${(0.5 - e.clientY / innerHeight) * 14}px`);
  });
}

/* ---------- Konto ---------- */
// Kopf für Offline-Spieler, 8x8 Pixel: h Haare, s Haut, w Augenweiß, e Auge, m Mund
const DEFAULT_HEAD = ['hhhhhhhh', 'hhhhhhhh', 'hhshhshh', 'hssssssh', 'swessews', 'ssssssss', 'sssmmsss', 'ssssssss'];
const HEAD_COLORS = { h: '#4a3428', s: '#e8bd9c', w: '#ffffff', e: '#35507e', m: '#b57f68' };
let headFor;
async function drawHead() {
  const key = `${state.account.mode}:${state.account.name}`;
  if (key === headFor) return;
  headFor = key;
  const ctx = $('head').getContext('2d');
  DEFAULT_HEAD.forEach((row, y) => [...row].slice(0, 8).forEach((c, x) => {
    ctx.fillStyle = HEAD_COLORS[c];
    ctx.fillRect(x, y, 1, 1);
  }));
  const { url } = await api.call('skin');
  if (!url || key !== headFor) return;
  const img = new Image();
  img.onload = () => {
    ctx.imageSmoothingEnabled = false;
    ctx.drawImage(img, 8, 8, 8, 8, 0, 0, 8, 8);
    ctx.drawImage(img, 40, 8, 8, 8, 0, 0, 8, 8);
  };
  img.src = url;
}

/* ---------- Anzeige ---------- */
function render() {
  if (!state) return;
  const { config, catalog, account } = state;
  const locked = busy || state.running;
  applyTheme(state.theme);
  english = state.lang === 'en';
  document.querySelectorAll('[data-lang]').forEach((b) => {
    b.classList.toggle('active', b.dataset.lang === state.lang);
    b.setAttribute('aria-pressed', b.dataset.lang === state.lang);
  });

  $('main').disabled = locked;
  $('main').firstChild.textContent = state.running ? 'Läuft' : busy ? 'Bitte warten' : !state.installed ? 'Installieren' : account.mode ? 'Spielen' : 'Anmelden';
  $('lead').textContent = state.running ? 'Minecraft läuft. Viel Erfolg!'
    : !state.installed ? 'Lädt Minecraft 1.8.9, Java, Forge und deine Mods. Das passiert nur einmal.'
    : account.mode ? 'Minecraft 1.8.9 ist startklar.' : 'Alles ist installiert. Melde dich an und leg los.';

  $('acc-name').textContent = account.name || 'Nicht angemeldet';
  $('acc-kind').textContent = account.mode === 'microsoft' ? 'Microsoft-Konto' : account.mode === 'offline' ? 'Offline' : 'Konto wählen';
  $('ms-name').hidden = $('ms-logout').hidden = !account.microsoft;
  $('ms-name').textContent = account.microsoft || '';
  $('ms-login').firstChild.textContent = !account.microsoft ? 'Mit Microsoft anmelden' : account.mode === 'microsoft' ? 'Konto wechseln' : `Als ${account.microsoft} spielen`;
  $('offline-text').textContent = account.owned
    ? 'Für Einzelspieler und Server im Offline-Modus. Große Server wie Hypixel brauchen ein Microsoft-Konto.'
    : 'Wird frei, sobald du dich einmal mit einem Konto angemeldet hast, das Minecraft: Java Edition besitzt. Danach geht es auch ohne Internet.';
  $('offline-name').disabled = $('offline-go').disabled = !account.owned || locked;
  $('ms-login').disabled = $('ms-logout').disabled = locked;
  if (document.activeElement !== $('offline-name') && !$('offline-name').value) $('offline-name').value = account.offlineName;
  drawHead();

  $('optifine').hidden = state.optifine;
  $('optifine-text').textContent = state.optifine ? 'Ist installiert.'
    : 'Bringt mehr FPS und Grafik-Optionen. OptiFine gibt es nur auf der eigenen Seite: dort auf Download klicken und hierher zurückkommen. Der Launcher findet die Datei selbst.';
  $('modlist').replaceChildren(...[...new Set(catalog.map((m) => m.category))].flatMap((cat) => [
    el('h3', { textContent: cat }),
    el('div', { className: 'group' }, ...catalog.filter((m) => m.category === cat).map((mod) => {
      const box = el('input', { type: 'checkbox', className: 'switch', checked: config.mods.includes(mod.id), disabled: locked });
      box.onchange = () => call('config', { mods: catalog.map((m) => m.id).filter((id) => (id === mod.id ? box.checked : config.mods.includes(id))) });
      return el('label', { className: 'row' }, el('span', {}, el('b', { textContent: mod.name }), el('small', { textContent: mod.description })), box);
    }))
  ]));
  $('custom').replaceChildren(...state.custom.map((name) => el('li', {}, name,
    el('button', { className: 'plain', textContent: 'Entfernen', disabled: locked, onclick: () => call('remove-mod', name) }))));
  $('add').disabled = locked;

  renderOnline();

  $('themes').replaceChildren(...THEMES.map((t) => {
    const b = el('button', { className: t.id === state.theme ? 'active' : '', onclick: () => call('theme', t.id) }, el('span', { textContent: t.name }));
    b.style.backgroundImage = `url(art/${t.id}.jpg)`;
    b.setAttribute('aria-pressed', t.id === state.theme);
    return b;
  }));

  $('profiles').replaceChildren(...PROFILES.map((p) => {
    const b = el('button', { className: 'cut' + (config.profile === p.id ? ' primary' : ''), disabled: locked, onclick: () => call('config', { profile: p.id }) }, el('span', { textContent: p.name }));
    b.setAttribute('role', 'radio');
    b.setAttribute('aria-checked', config.profile === p.id);
    return b;
  }));
  $('profile-note').replaceChildren(PROFILES.find((p) => p.id === config.profile).text, state.optifine ? '' : ' Mit OptiFine wirkt das Profil deutlich stärker, du findest es unter Mods.');

  $('ram').max = state.maxRam;
  $('ram').value = config.ram;
  $('ramout').textContent = `${config.ram} GB`;
  $('fullbright').checked = config.fullbright;
  localize();
}

async function call(name, arg) {
  const res = await api.call(name, arg);
  if (res.state) state = res.state;
  render();
  if (!res.ok) message(res.error, true);
  return res;
}

async function work(name, arg) {
  busy = true;
  message();
  render();
  $('progress').hidden = false;
  const res = await api.call(name, arg);
  busy = false;
  $('progress').hidden = true;
  if (res.state) state = res.state;
  render();
  if (!res.ok) message(res.error, true);
  return res;
}

$('main').onclick = async () => {
  if (state.installed && !state.account.mode) return go('login');
  const install = !state.installed;
  const res = await work(install ? 'install' : 'play');
  if (res.ok && install) message('Installation fertig.');
};

api.onProgress(({ text, value }) => {
  $('progress').querySelector('i').style.width = `${Math.round(value * 100)}%`;
  $('progress').querySelector('span').textContent = text;
  localize($('progress'));
});
api.onExit(async ({ failed, crash }) => {
  await call('state');
  if (!failed) return;
  go('home');
  message('Minecraft wurde mit einem Fehler beendet.', true, { label: crash ? 'Absturzbericht öffnen' : 'Spiel-Log öffnen', run: () => call(crash ? 'crash' : 'gamelog') });
});

$('ms-login').onclick = async () => {
  const back = state.account.microsoft && state.account.mode === 'offline';
  message(back ? '' : 'Das Microsoft-Fenster ist offen.');
  const res = await call(back ? 'use-microsoft' : 'login');
  if (!res.ok) return;
  if (res.done === false) return message('Anmeldung abgebrochen.');
  go('home');
};
$('ms-logout').onclick = () => call('logout');
$('offline-form').onsubmit = async (e) => {
  e.preventDefault();
  if ((await call('offline', $('offline-name').value.trim())).ok) go('home');
};

document.querySelectorAll('[data-lang]').forEach((b) => (b.onclick = () => call('lang', b.dataset.lang)));
document.querySelectorAll('[data-go]').forEach((b) => (b.onclick = () => go(b.dataset.go)));
/* ---------- Online ---------- */
let unread = 0;
let lastChat = null;
let picked = null;
let form = null;
const RANKS = { owner: 'Owner', premium: 'Premium', player: 'Player' };
const STATUS = { server: 'Auf einem Server', solo: 'Einzelspieler', menu: 'Im Hauptmenü', launcher: 'Im Launcher' };
const badge = (rank) => {
  const b = el('span', { className: `badge ${rank}`, title: RANKS[rank] });
  b.setAttribute('role', 'img');
  b.setAttribute('aria-label', RANKS[rank]);
  return b;
};

function renderOnline() {
  const o = state.online;
  $('owner-name').textContent = o.ownerName;
  $('to-owner').firstChild.textContent = o.owner.loggedIn ? 'Owner-Bereich' : 'Owner-Anmeldung';
  $('online-count').textContent = !o.connected ? 'Verbindung wird aufgebaut ...' : `${o.online.length} online`;
  $('visible').checked = o.visible;
  $('people').replaceChildren(...o.online.map((p) => el('li', {}, badge(p.rank), p.name + (p.me ? ' (du)' : ''), el('small', { textContent: STATUS[p.status] || '' }))));

  const list = $('chat');
  const last = o.chat.length ? o.chat[o.chat.length - 1].id : null;
  if (last !== lastChat || !list.children.length) {
    const bottom = list.scrollHeight - list.scrollTop - list.clientHeight < 60;
    const at = o.chat.findIndex((m) => m.id === lastChat);
    if (document.body.dataset.tab !== 'online') unread += o.chat.slice(at + 1).filter((m) => !m.own).length;
    lastChat = last;
    list.replaceChildren(...(o.chat.length ? o.chat.map((m) => el('li', {}, badge(m.rank), el('b', { textContent: m.name }),
      el('time', { textContent: new Date(m.time).toLocaleTimeString(english ? 'en-GB' : 'de-DE', { hour: '2-digit', minute: '2-digit' }) }), el('p', { textContent: m.text })))
      : [el('li', { className: 'empty', textContent: 'Noch keine Nachrichten. Schreib die erste!' })]));
    if (bottom) list.scrollTop = list.scrollHeight;
  }
  $('unread').hidden = !unread;
  $('unread').textContent = unread;
  $('chat-text').disabled = $('chat-send').disabled = !o.name;
  $('chat-text').placeholder = o.name ? 'Nachricht an alle' : 'Melde dich zuerst mit deinem Spielkonto an';
  renderOwner(o);
  localize($('online'));
  localize($('owner'));
}

function renderOwner(o) {
  const show = o.owner.loggedIn ? 'manage' : form || (o.owner.registered ? 'login-form' : 'register-form');
  for (const id of ['register-form', 'login-form', 'manage']) $(id).hidden = id !== show;
  $('has-login').hidden = !o.owner.registered;
  if (!$('log-user').value && document.activeElement !== $('log-user')) $('log-user').value = o.owner.user;
  if (show !== 'manage') return;

  const known = new Map(o.owner.list.map((p) => [p.name.toLowerCase(), p]));
  for (const p of o.online) if (!known.has(p.name.toLowerCase())) known.set(p.name.toLowerCase(), { name: p.name, rank: p.rank, cosmetics: [], muted: false });
  const live = new Set(o.online.map((p) => p.name.toLowerCase()));
  const order = ['owner', 'premium', 'player'];
  const players = [...known.values()].sort((a, b) => order.indexOf(a.rank) - order.indexOf(b.rank) || a.name.localeCompare(b.name));
  $('players').replaceChildren(...players.map((p) => el('li', {}, el('button', {
    type: 'button', className: picked === p.name.toLowerCase() ? 'active' : '', onclick: () => { picked = p.name.toLowerCase(); render(); }
  }, badge(p.rank), p.name, el('i', { textContent: p.muted ? 'Stumm' : live.has(p.name.toLowerCase()) ? 'Online' : '' })))));

  const p = known.get(picked);
  if (!p) return $('player').replaceChildren(el('p', { textContent: 'Wähle links einen Spieler oder füge oben einen Namen hinzu.' }));
  if (p.rank === 'owner') return $('player').replaceChildren(el('h3', { textContent: p.name }), el('p', { textContent: 'Das bist du. Der Owner hat immer alles frei.' }));
  const edit = (change) => call('owner-edit', { name: p.name, ...change });
  const cut = (text, on, onclick) => {
    const b = el('button', { type: 'button', className: 'cut' + (on ? ' primary' : ''), onclick }, el('span', { textContent: text }));
    b.setAttribute('aria-pressed', on);
    return b;
  };
  const mute = el('input', { type: 'checkbox', className: 'switch', checked: p.muted, onchange: () => edit({ mute: !p.muted }) });
  $('player').replaceChildren(
    el('h3', { textContent: p.name }),
    el('div', { className: 'choices' }, cut('Player', p.rank === 'player', () => edit({ rank: 'player' })), cut('Premium', p.rank === 'premium', () => edit({ rank: 'premium' }))),
    ...(p.rank === 'premium' ? [el('p', { textContent: 'Premium hat alle Cosmetics frei.' })] : [
      el('p', { textContent: 'Player haben die normalen Cosmetics. Hier schaltest du einzelne besondere frei:' }),
      ...[...new Set(COSMETICS.map((c) => c.group))].flatMap((g) => [el('h4', { textContent: g }), el('div', { className: 'cosmetics' },
        ...COSMETICS.filter((c) => c.group === g).map((c) => cut(c.name, p.cosmetics.includes(c.id), () => edit({ cosmetic: c.id, on: !p.cosmetics.includes(c.id) }))))])
    ]),
    el('label', { className: 'row' }, el('span', {}, el('b', { textContent: 'Im Chat stumm schalten' })), mute),
    el('div', { className: 'buttons' }, el('button', { type: 'button', className: 'plain', textContent: 'Aus der Liste entfernen', onclick: () => { picked = null; edit({ remove: true }); } }))
  );
}

api.onOnline((o) => {
  if (!state) return;
  state.online = o;
  renderOnline();
});
$('chat-form').onsubmit = async (e) => {
  e.preventDefault();
  const text = $('chat-text').value;
  if (!text.trim()) return;
  message();
  if ((await call('chat', text)).ok) $('chat-text').value = '';
  $('chat').scrollTop = $('chat').scrollHeight;
  $('chat-text').focus();
};
$('visible').onchange = () => call('visible', $('visible').checked);
$('to-owner').onclick = () => go('owner');
$('owner-back').onclick = () => go('online');
$('use-code').onclick = () => { form = 'register-form'; render(); };
$('has-login').onclick = () => { form = 'login-form'; render(); };
$('register-form').onsubmit = async (e) => {
  e.preventDefault();
  if ($('reg-pass').value !== $('reg-pass2').value) return message('Die beiden Passwörter sind nicht gleich.', true);
  const res = await call('owner-register', { code: $('reg-code').value, user: $('reg-user').value.trim(), password: $('reg-pass').value, keep: $('reg-keep').checked });
  if (!res.ok) return;
  $('register-form').reset();
  form = null;
  render();
  message('Du bist jetzt als Owner angemeldet.');
};
$('login-form').onsubmit = async (e) => {
  e.preventDefault();
  const res = await call('owner-login', { user: $('log-user').value.trim(), password: $('log-pass').value, keep: $('log-keep').checked });
  $('log-pass').value = '';
  if (res.ok) message();
};
$('owner-logout').onclick = () => { form = null; call('owner-logout'); };
$('add-form').onsubmit = async (e) => {
  e.preventDefault();
  const name = $('add-name').value.trim();
  if (!(await call('owner-edit', { name })).ok) return;
  $('add-name').value = '';
  picked = name.toLowerCase();
  message();
  render();
};
$('optifine').onclick = () => call('page', 'optifine');
$('add').onclick = () => call('add-mod');
for (const id of ['folder', 'log', 'gamelog']) $(id).onclick = () => call(id);
$('shortcut').onclick = async () => {
  if ((await call('shortcut')).ok) message('Die Verknüpfung liegt auf deinem Desktop.');
};
$('ram').oninput = () => ($('ramout').textContent = `${$('ram').value} GB`);
$('ram').onchange = () => call('config', { ram: Number($('ram').value) });
$('fullbright').onchange = () => call('config', { fullbright: $('fullbright').checked });
addEventListener('focus', () => { if (!busy) call('state'); });

go('home');
particles();
call('state');
