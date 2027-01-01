// The viewer: list on the left, one screen you can tap through, or every screen at once.
const blocks = [];
const groups = SCREENS.trim().split(/\n(?=# )/).map(sec => {
  const [title, ...rest] = sec.split(/\n(?=@)/);
  return { title: title.replace('# ', '').trim(), ids: rest.map(b => { const h = b.trim().split('\n')[0].split('|'); const id = h[0].slice(1); blocks.push({ id, name: h[1], stage: h[2], from: h[3], src: b }); return id; }) };
});
const byId = Object.fromEntries(blocks.map(b => [b.id, b]));
const order = blocks.map(b => b.id);
const links = Object.fromEntries(FLOWS.trim().split('\n').map(line => {
  const cut = line.indexOf(' ');
  return [line.slice(0, cut), line.slice(cut + 1).split(';').map(p => { const i = p.lastIndexOf('>'); return [p.slice(0, i).trim(), p.slice(i + 1).trim()]; })];
}));

const TAPPABLE = '.okline,.notif,.tabs span,.seg span,.crumbs span,.dirs b,.tile2,.tools b,.fab,.sortline span,.sortline b,.quick b,.toast b,.mark,.round,.row,.pill,.card,nav span,.chip,.menu div,.opt,.f,.th,.keys b,.search,.field,.doc,.photo,.big';
const textOf = el => el.textContent.replace(/\s+/g, ' ').trim().toLowerCase();
// The element a label means: an icon, or the best match among the tappable parts.
function find(phone, label) {
  // ~name is the ⋮ of that row.
  if (label.startsWith('~')) return find(phone, label.slice(1))?.querySelector('em');
  if (label.startsWith('@')) return phone.querySelector(`[data-i="${label.slice(1)}"]`);
  const want = label.toLowerCase();
  const all = [...phone.querySelectorAll(TAPPABLE)].reverse();
  const name = el => { const s = el.querySelector('strong'); return s ? textOf(s) : textOf(el).replace(/^(pdf|doc|xls|csv|img|bak)(?=\S)/, ''); };
  return all.find(el => name(el) === want) || all.find(el => name(el).startsWith(want)) || all.find(el => textOf(el).includes(want));
}

const app = document.getElementById('app');
const q = new URLSearchParams(location.search);
document.documentElement.dataset.theme = q.get('theme') || 'light';

if (q.has('s')) {
  // One section as a plain sheet, for the pictures in preview/.
  const g = groups[+q.get('s')];
  document.body.classList.add('shot');
  app.innerHTML = `<section><h1>${g.title} <small>${g.ids.length} screens</small></h1><div class="grid">${g.ids.map(id => screen(byId[id].src)).join('')}</div></section>`;
} else {
  let current = 'A01', history = [], all = false, how = 'push', still = matchMedia('(prefers-reduced-motion: reduce)').matches;
  app.innerHTML = `<aside><h2>PaperVault</h2><input id="find" placeholder="Find a screen (${order.length})"><div id="list"></div></aside>
    <main><header><button id="mode">All screens</button><button id="theme">Light / dark</button><button id="hints">Show taps</button><button id="motion">Motion</button></header><div id="view"></div></main>`;
  const view = document.getElementById('view'), listEl = document.getElementById('list');

  function drawList(filter = '') {
    const f = filter.toLowerCase();
    listEl.innerHTML = groups.map(g => {
      const hit = g.ids.filter(id => `${id} ${byId[id].name}`.toLowerCase().includes(f));
      return hit.length ? `<details ${f || g.ids.includes(current) ? 'open' : ''}><summary>${g.title} <small>${hit.length}</small></summary>${hit.map(id => `<a href="#${id}" class="${id === current ? 'on' : ''}"><b>${id}</b> ${byId[id].name}</a>`).join('')}</details>` : '';
    }).join('');
  }

  const go = (id, back) => { if (!byId[id]) return; if (!back && id !== current) history.push(current); how = back ? 'pop' : 'push'; current = id; all = false; location.hash = id; draw(); };
  const goBack = () => { const id = history.pop(); if (id) go(id, true); else go(order[Math.max(order.indexOf(current) - 1, 0)], true); };
  const step = n => go(order[(order.indexOf(current) + n + order.length) % order.length]);

  function draw() {
    document.getElementById('mode').textContent = all ? 'One screen' : 'All screens';
    drawList(document.getElementById('find').value);
    if (all) {
      view.innerHTML = groups.map(g => `<section><h1>${g.title} <small>${g.ids.length}</small></h1><div class="grid">${g.ids.map(id => screen(byId[id].src)).join('')}</div></section>`).join('');
      return;
    }
    const b = byId[current];
    const out = links[current] || [];
    const from = order.filter(id => (links[id] || []).some(l => l[1] === current));
    const chip = (id, label) => `<a href="#${id}">${label ? `<i>${label}</i> → ` : ''}<b>${id}</b> ${byId[id].name}</a>`;
    view.innerHTML = `<div class="player"><div class="stage">${screen(b.src)}<div class="steps"><button id="prev">‹ Previous</button><button id="back">Back</button><button id="next">Next ›</button></div></div>
      <div class="info"><h1>${b.id} · ${b.name}</h1><p>${b.stage} · from ${b.from}</p>
      <h4>Tap on the phone, or go to</h4>${out.length ? out.map(([l, t]) => chip(t, l === '*' ? 'anywhere' : l.replace('@', '') )).join('') : '<p>Nothing further from here. Use Back.</p>'}
      <h4>Comes from</h4>${from.length ? from.map(id => chip(id)).join('') : `<p>${ENTRIES[b.id] || MORE[b.id[0]] || 'Start of the app'}</p>`}</div></div>`;
    const phone = view.querySelector('.phone');
    // A sheet, dialog or menu moves by itself over a still screen; a new screen slides.
    if (!still) phone.classList.add(phone.querySelector('.sheet,.dialog,.menu,.preview') ? 'layer' : how);
    for (const [label, target] of out) {
      if (label === '*') continue;
      const el = find(phone, label);
      if (el) el.dataset.go = target;
    }
  }

  // Holding a row is the same as its ⋮.
  let holding, held = false;
  view.addEventListener('pointerdown', e => {
    held = false;
    const dots = e.target.closest('.row')?.querySelector('em[data-go]');
    if (dots) holding = setTimeout(() => { held = true; go(dots.dataset.go); }, 450);
  });
  for (const end of ['pointerup', 'pointerleave', 'pointercancel']) view.addEventListener(end, () => clearTimeout(holding));
  view.addEventListener('click', e => {
    if (held) { held = false; return; }
    if (e.target.id === 'prev') return step(-1);
    if (e.target.id === 'next') return step(1);
    if (e.target.id === 'back') return goBack();
    const shot = e.target.closest('figure');
    if (all) { if (shot) go(shot.id.slice(1)); return; }
    if (!e.target.closest('.phone')) return;
    const hot = e.target.closest('[data-go]');
    if (hot) return go(hot.dataset.go);
    const part = e.target.closest('.round,.pill');
    if (part && (/^(back|x)$/.test(part.dataset.i || '') || /^(cancel|close|not now)/i.test(part.textContent))) return goBack();
    const any = (links[current] || []).find(l => l[0] === '*');
    if (any) return go(any[1]);
    // Nothing is wired here: show what is.
    view.classList.add('flash'); setTimeout(() => view.classList.remove('flash'), 600);
  });
  document.getElementById('mode').onclick = () => { all = !all; draw(); };
  document.getElementById('theme').onclick = () => { const d = document.documentElement.dataset; d.theme = d.theme === 'dark' ? 'light' : 'dark'; };
  document.getElementById('hints').onclick = () => view.classList.toggle('hints');
  const motion = document.getElementById('motion');
  const label = () => { motion.textContent = still ? 'Motion: off' : 'Motion: on'; };
  motion.onclick = () => { still = !still; label(); };
  label();
  document.getElementById('find').oninput = e => drawList(e.target.value);
  addEventListener('keydown', e => { if (e.target.tagName === 'INPUT') return; if (e.key === 'ArrowRight') step(1); if (e.key === 'ArrowLeft') step(-1); if (e.key === 'Backspace') goBack(); });
  addEventListener('hashchange', () => { const id = location.hash.slice(1); if (byId[id] && (id !== current || all)) go(id); });
  if (byId[location.hash.slice(1)]) current = location.hash.slice(1);
  draw();

  if (q.has('check')) {
    // For build.js: links that point nowhere, and screens no path reaches.
    const missing = [];
    for (const [id, out] of Object.entries(links)) {
      const box = document.createElement('div'); box.innerHTML = screen(byId[id].src);
      for (const [label, target] of out) {
        if (!byId[target]) missing.push(`${id}:${target}?`);
        else if (label !== '*' && !find(box, label)) missing.push(`${id}:${label}`);
      }
    }
    const seen = new Set(['A01', ...Object.keys(ENTRIES)]), todo = [...seen];
    while (todo.length) for (const [, t] of links[todo.pop()] || []) if (!seen.has(t)) { seen.add(t); todo.push(t); }
    document.body.dataset.missing = missing.join('; ') || 'none';
    document.body.dataset.unreached = order.filter(id => !seen.has(id) && !MORE[id[0]]).join(' ') || 'none';
    // Tap through for real: A01 to A02 to A03.
    view.querySelector('.phone').click(); view.querySelector('[data-go]').click();
    document.body.dataset.walked = current;
    // Screens whose content does not fit in the phone.
    all = true; draw();
    document.body.dataset.over = [...view.querySelectorAll('figure')].filter(f => {
      const b = f.querySelector('.body'), l = f.querySelector('.sheet,.dialog');
      return b.scrollHeight > b.clientHeight + 2 || (l && l.scrollHeight > l.clientHeight + 2);
    }).map(f => f.id.slice(1)).join(' ') || 'none';
  }
}
