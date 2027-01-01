// Draws the screens in screens.js. Each screen starts "@id|name|stage|source", then one part per line.
const P = {
  back: 'M15 5l-7 7 7 7', more: 'M5 12h.01M12 12h.01M19 12h.01', plus: 'M12 5v14M5 12h14', x: 'M6 6l12 12M18 6L6 18',
  check: 'M5 12l5 5L20 7', search: 'M11 4a7 7 0 100 14 7 7 0 000-14zM21 21l-5-5', lock: 'M6 11h12v9H6zM8 11V8a4 4 0 018 0v3',
  file: 'M7 3h7l5 5v13H7zM14 3v5h5', folder: 'M3 6h6l2 2h10v11H3z', home: 'M4 11l8-7 8 7v9H4z', key: 'M15 4a5 5 0 11-4 8l-7 7v-4h3v-3h3l1-1',
  gear: 'M12 9a3 3 0 100 6 3 3 0 000-6zM12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M19 5l-2 2M7 17l-2 2',
  share: 'M12 15V4M8 8l4-4 4 4M5 13v7h14v-7', trash: 'M4 7h16M9 7V4h6v3M6 7l1 14h10l1-14', cam: 'M4 8h4l2-3h4l2 3h4v11H4zM12 10a3 3 0 100 6 3 3 0 000-6z',
  mic: 'M9 5a3 3 0 016 0v6a3 3 0 01-6 0zM5 11a7 7 0 0014 0M12 18v3', play: 'M7 4l13 8-13 8z', pen: 'M4 20l4-1L19 8l-3-3L5 16z',
  cloud: 'M7 18a4 4 0 010-8 6 6 0 0111 1 3.5 3.5 0 010 7z', star: 'M12 3l3 6 6 1-4.500 4 1 6-5.500-3-5.500 3 1-6L3 10l6-1z',
  sort: 'M8 4v16M4 16l4 4 4-4M16 20V4M12 8l4-4 4 4', copy: 'M9 9h11v11H9zM5 15H4V4h11v1', grid: 'M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z',
  eye: 'M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12zM12 9a3 3 0 100 6 3 3 0 000-6z', undo: 'M9 7L4 12l5 5M4 12h11a5 5 0 010 10', finger: 'M7 20c1-3 1-5 1-8a4 4 0 018 0c0 3 0 6-1 9M12 12c0 4 0 7-2 10M4 15c1-6-1-12 8-12 6 0 8 4 8 9',
  warn: 'M12 3l10 18H2zM12 10v5M12 18h.01', qr: 'M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h2v2h-2zM18 18h2v2h-2zM18 14h2M14 18v2',
};
const ic = n => `<svg data-i="${n}" viewBox="0 0 24 24"><path d="${P[n] || P.file}"/></svg>`;
const esc = s => s.replace(/&/g, '&amp;').replace(/</g, '&lt;');
const list = s => s.split('|').map(x => x.trim());
const on = s => s.endsWith('*') ? [s.slice(0, -1), ' on'] : [s, ''];
const TYPE = { PDF: '#ff5b4f', DOC: '#0a84ff', XLS: '#34c759', PPT: '#ff9f0a', CSV: '#00bfb3', DIR: '#5e5ce6', ZIP: '#8a6d3b', APK: '#3ddc84', MP4: '#d6336c', IMG: '#ff4f8b', BAK: '#5e5ce6', KEY: '#ff9f0a', TXT: '#8a93a6' };

const PART = {
  top: a => { const [l, t, r] = list(a); return `<div class="top">${l ? `<b class="round" data-i="${l}">${ic(l)}</b>` : '<i></i>'}<span>${esc(t || '')}</span>${r ? r.split(',').map(i => `<b class="round" data-i="${i}">${ic(i)}</b>`).join('') : '<i></i>'}</div>`; },
  eye: a => `<div class="eyebrow">${esc(a)}</div>`,
  h: a => `<h2>${esc(a)}</h2>`,
  sec: a => `<h4>${esc(a)}</h4>`,
  text: a => `<p>${esc(a)}</p>`,
  search: a => `<div class="search">${ic('search')}<span>${esc(a)}</span></div>`,
  chips: a => `<div class="chips">${list(a).map(c => { const [t, o] = on(c); return `<span class="chip${o}">${esc(t)}</span>`; }).join('')}</div>`,
  row: a => { const [k, t, s, r] = list(a); const lead = TYPE[k] ? `<b class="tile" style="--c:${TYPE[k]}">${k === 'DIR' ? ic('folder') : k}</b>` : `<b class="tile soft">${ic(k)}</b>`; const end = !r ? '' : r === 'on' || r === 'off' ? `<u class="tg ${r}"></u>` : r.split(' ').every(i => P[i]) ? `<em>${r.split(' ').map(ic).join('')}</em>` : `<em>${esc(r)}</em>`; return `<div class="row">${lead}<div><strong>${esc(t)}</strong>${s ? `<small>${esc(s)}</small>` : ''}</div>${end}</div>`; },
  cards: a => `<div class="cards">${list(a).map(c => { const [tone, t, s] = c.split(':'); return `<div class="card ${tone}"><strong>${esc(t)}</strong>${s ? `<small>${esc(s)}</small>` : ''}</div>`; }).join('')}</div>`,
  files: a => `<div class="files">${list(a).map(c => { const [k, n] = c.split(':'); const [t, o] = on(n); return `<div class="f${o}"><b style="--c:${TYPE[k]}">${k === 'DIR' ? ic('folder') : k}</b><small>${esc(t)}</small></div>`; }).join('')}</div>`,
  field: a => { const [l, v] = list(a); return `<label class="field"><small>${esc(l)}</small><span>${esc(v || '')}</span></label>`; },
  opt: a => list(a).map(c => { const [t, o] = on(c); return `<div class="opt${o}"><u></u>${esc(t)}</div>`; }).join(''),
  btn: a => `<button class="pill">${esc(a)}</button>`,
  btn2: a => `<button class="pill ghost">${esc(a)}</button>`,
  danger: a => `<button class="pill red">${esc(a)}</button>`,
  prog: a => { const [v, t] = list(a); return `<div class="prog"><span>${esc(t)}</span><div><i style="width:${v}%"></i></div></div>`; },
  note: a => `<div class="banner">${ic('warn')}<span>${esc(a)}</span></div>`,
  big: a => { const [i, t, s] = list(a); return `<div class="big"><b>${ic(i)}</b><strong>${esc(t)}</strong><small>${esc(s || '')}</small></div>`; },
  page: a => `<div class="doc"><strong>${esc(a)}</strong>${'<i></i>'.repeat(11)}</div>`,
  mark: a => `<div class="mark">${esc(a)}</div>`,
  thumbs: a => `<div class="thumbs">${list(a).map(c => { const [t, o] = on(c); return `<div class="th${o}"><div><i></i><i></i><i></i><i></i></div><small>${esc(t)}</small></div>`; }).join('')}</div>`,
  photo: a => `<div class="photo"><span>${esc(a)}</span></div>`,
  sheetgrid: a => `<div class="fx">fx &nbsp; ${esc(a)}</div><table>${['|A|B|C', '1|Item|Qty|Cost', '2|Paper|4|220', '3|Ink|2|900', '4|Files|10|150', '5|Total|16|1270', '6|||'].map(r => `<tr>${r.split('|').map(c => `<td>${c}</td>`).join('')}</tr>`).join('')}</table>`,
  pad: a => `<div class="pad"><svg viewBox="0 0 200 80"><path d="M10 55C30 5 45 5 40 45S60 70 75 35s10 30 30 15 15-30 25-5 30 15 60-15"/></svg><small>${esc(a)}</small></div>`,
  pin: a => `<div class="dots">${'<i class="f"></i>'.repeat(+a)}${'<i></i>'.repeat(4 - +a)}</div><div class="keys">${['1', '2', '3', '4', '5', '6', '7', '8', '9', '', '0', '⌫'].map(k => `<b${k ? '' : ' class="no"'}>${k}</b>`).join('')}</div>`,
  swatch: () => `<div class="sw">${['#0a84ff', '#5e5ce6', '#ff4f8b', '#ff5b4f', '#ff9f0a', '#34c759', '#00bfb3', '#6750a4'].map((c, i) => `<b style="background:${c}"${i ? '' : ' class="on"'}></b>`).join('')}</div>`,
  wave: a => `<div class="wave">${Array.from({ length: 28 }, (_, i) => `<i style="height:${8 + (i * 37) % 34}px"></i>`).join('')}<small>${esc(a)}</small></div>`,
  nodes: a => { const [c, ...r] = list(a); return `<div class="mind"><b>${esc(c)}</b>${r.map(x => `<span>${esc(x)}</span>`).join('')}</div>`; },
  code: a => `<div class="qr">${ic('qr')}<small>${esc(a)}</small></div>`,
  quick: a => `<div class="quick">${list(a).map(c => { const [t, i] = c.split(':'); return `<b>${ic(i)}<small>${esc(t)}</small></b>`; }).join('')}</div>`,
  preview: a => { const [t, m] = list(a); return `<div class="preview"><s></s><header><div><strong>${esc(t)}</strong><small>${esc(m)}</small></div><b class="round" data-i="more">${ic('more')}</b><b class="round" data-i="x">${ic('x')}</b></header><div class="doc">${'<i></i>'.repeat(9)}</div></div>`; },
  toast: a => { const [t, act] = list(a); return `<div class="toast"><span>${esc(t)}</span>${act ? `<b>${esc(act)}</b>` : ''}</div>`; },
  skeleton: a => '<div class="skel"><b></b><div><i></i><i></i></div></div>'.repeat(+a),
  tabs: a => `<div class="tabs">${list(a).map(x => { const [t, o] = on(x); return `<span class="${o.trim()}">${esc(t)}</span>`; }).join('')}</div>`,
  seg: a => `<div class="seg">${list(a).map(x => { const [t, o] = on(x); return `<span class="${o.trim()}">${esc(t)}</span>`; }).join('')}</div>`,
  crumbs: a => `<div class="crumbs">${list(a).map(x => `<span>${esc(x)}</span>`).join('<i>›</i>')}</div>`,
  sort: a => { const [t, v] = list(a); return `<div class="sortline"><span>${esc(t)}</span><b data-i="${v}">${ic(v)}</b></div>`; },
  dirs: a => `<div class="dirs">${list(a).map(x => { const [n, m, i] = x.split(':'); return `<b>${ic('folder')}<span><strong>${esc(n)}</strong><small>${esc(m)}</small></span>${i ? ic(i) : ''}</b>`; }).join('')}</div>`,
  tiles: a => `<div class="tiles">${list(a).map(x => { const [t, n, m, mark] = x.split(':'); return `<div class="tile2${mark === 'x' ? ' on' : ''}"><div class="sheetpic">${`<em style="--c:${TYPE[t === 'LOCK' || t === 'TXT' ? 'PDF' : t]}">${t === 'LOCK' || t === 'TXT' ? 'PDF' : t}</em>`}${mark ? `<u>${mark === 'x' ? ic('check') : ''}</u>` : ''}</div><strong>${esc(n)}</strong><small>${t === 'LOCK' ? '🔒 ' : ''}${esc(m)}</small></div>`; }).join('')}</div>`,
  tools: a => `<div class="tools">${list(a).map(x => { const [t, i] = x.split(':'); return `<b>${ic(i)}<small>${esc(t)}</small></b>`; }).join('')}</div>`,
  fab: a => `<div class="fab">${ic('plus')}<span>${esc(a)}</span></div>`,
  ok: a => `<div class="okline">${ic('check')}<span>${esc(a)}</span></div>`,
  pagenum: a => `<div class="pagenum">${esc(a)}</div>`,
  slider: a => { const [l, v, t] = list(a); return `<div class="slider"><small>${esc(l)}</small><div><i style="width:${v}%"></i><b style="left:${v}%"></b></div><span>${esc(t || '')}</span></div>`; },
  notif: a => { const [t, m, p] = list(a); return `<div class="notif"><small>PaperVault · now</small><strong>${esc(t)}</strong><span>${esc(m)}</span>${p ? `<div><i style="width:${p}%"></i></div>` : ''}</div>`; },
  gap: () => '<div class="gap"></div>',
  dock: a => `<nav>${list(a).map(c => { const [t, o] = on(c); const [i, l] = t.split(':'); return `<span class="${o.trim()}">${ic(i)}${l ? `<small>${esc(l)}</small>` : ''}</span>`; }).join('')}</nav>`,
};

function screen(block) {
  const [head, ...lines] = block.trim().split('\n');
  const [id, name, stage] = list(head);
  let body = '', float = '', layer = null, inner = '';
  for (const line of lines) {
    const cut = line.indexOf(' '), k = cut < 0 ? line : line.slice(0, cut), a = cut < 0 ? '' : line.slice(cut + 1);
    if (k === 'sheet' || k === 'dialog') layer = { k, a };
    else if (k === 'quick') float += PART[k](a);
    else if (k === 'menu') float += `<div class="menu">${list(a).map(c => { const [t, i] = c.split(':'); return `<div><span>${esc(t)}</span>${ic(i || 'check')}</div>`; }).join('')}</div>`;
    else if (!PART[k]) throw new Error(`Unknown part "${k}" in ${id}`);
    else if (layer) inner += PART[k](a);
    else if (k === 'dock' || k === 'fab' || k === 'toast') float += PART[k](a);
    else body += PART[k](a);
  }
  if (layer) float += `<div class="scrim"></div><div class="${layer.k}">${layer.k === 'sheet' ? '<s></s>' : ''}<h3>${esc(layer.a)}</h3>${inner}</div>`;
  return `<figure id="${id}"><div class="phone"><div class="status"><span>9:41</span><span>●●●</span></div><div class="body">${body}</div>${float}</div><figcaption><b>${id.slice(1)}</b> ${esc(name)} <em>${esc(stage)}</em></figcaption></figure>`;
}
