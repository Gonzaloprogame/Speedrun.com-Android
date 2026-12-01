// Low-poly pixel world for the Speedrun Mobile TikTok promo.
// Rendered at 270x480 (nearest-neighbour upscaled x4 later => chunky pixels).
// Everything is a pure function of time t, so frames can be rendered in any order.
import * as THREE from 'three';

const W = 216, H = 384;
const TL = window.TIMELINE;

const renderer = new THREE.WebGLRenderer({ antialias: false, preserveDrawingBuffer: true });
renderer.setPixelRatio(1);
renderer.setSize(W, H);
document.body.appendChild(renderer.domElement);

const scene = new THREE.Scene();
const camera = new THREE.PerspectiveCamera(52, W / H, 0.1, 500);

// ---------------------------------------------------------------- helpers
function rng(seed) { // mulberry32
  return () => { seed |= 0; seed = (seed + 0x6D2B79F5) | 0; let t = Math.imul(seed ^ (seed >>> 15), 1 | seed); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
}
const mats = new Map();
function mat(color, emissive = 0) {
  const k = color + ':' + emissive;
  if (!mats.has(k)) mats.set(k, new THREE.MeshLambertMaterial({ color, flatShading: true, emissive: emissive ? color : 0x000000, emissiveIntensity: emissive }));
  return mats.get(k);
}
function box(w, h, d, color, x = 0, y = 0, z = 0, em = 0) {
  const m = new THREE.Mesh(new THREE.BoxGeometry(w, h, d), mat(color, em));
  m.position.set(x, y, z); return m;
}
const clamp = (v, a = 0, b = 1) => Math.min(b, Math.max(a, v));
const easeOut = (t) => 1 - Math.pow(1 - clamp(t), 3);
const easeOutBack = (t) => { t = clamp(t); const c1 = 1.9, c3 = c1 + 1; return 1 + c3 * Math.pow(t - 1, 3) + c1 * Math.pow(t - 1, 2); };

// ---------------------------------------------------------------- sky, lights, fog
function gradientTexture(stops) {
  const c = document.createElement('canvas'); c.width = 4; c.height = 256;
  const g = c.getContext('2d'); const gr = g.createLinearGradient(0, 0, 0, 256);
  stops.forEach(([o, col]) => gr.addColorStop(o, col)); g.fillStyle = gr; g.fillRect(0, 0, 4, 256);
  const t = new THREE.CanvasTexture(c); t.colorSpace = THREE.SRGBColorSpace; return t;
}
const SKIES = {
  dusk: gradientTexture([[0, '#1b1040'], [0.45, '#5b2a86'], [0.75, '#e0568f'], [1, '#ffb36b']]),
  night: gradientTexture([[0, '#070818'], [0.55, '#1d1450'], [1, '#2a6f86']]),
  day: gradientTexture([[0, '#2a3f9e'], [0.6, '#6a7fe0'], [1, '#b7f0e6']]),
};
const FOGS = { dusk: 0xe0739a, night: 0x22305a, day: 0x9fd8e6 };
scene.add(new THREE.HemisphereLight(0xcfe0ff, 0x45305e, 1.25));
const sun = new THREE.DirectionalLight(0xfff0d0, 2.2); sun.position.set(12, 22, 14); scene.add(sun);
scene.fog = new THREE.Fog(0xe0739a, 40, 140);

// ---------------------------------------------------------------- characters
const SKIN = 0xf2c7a0;
function makeRunner({ body, accent, pants = 0x2b2f4a, hair = 0x3a2416, cap = true, scarf = true }) {
  const g = new THREE.Group();
  const hips = new THREE.Group(); hips.position.y = 1.05; g.add(hips);
  const torso = new THREE.Group(); hips.add(torso);
  torso.add(box(0.8, 0.95, 0.5, body, 0, 0.5, 0));
  torso.add(box(0.82, 0.18, 0.52, accent, 0, 0.12, 0)); // belt
  const head = new THREE.Group(); head.position.y = 1.25; torso.add(head);
  head.add(box(0.72, 0.68, 0.66, SKIN, 0, 0.2, 0));
  head.add(box(0.74, 0.22, 0.68, hair, 0, 0.5, 0));
  head.add(box(0.12, 0.14, 0.04, 0x111122, -0.16, 0.22, 0.34)); // eyes
  head.add(box(0.12, 0.14, 0.04, 0x111122, 0.16, 0.22, 0.34));
  if (cap) { head.add(box(0.78, 0.2, 0.72, accent, 0, 0.62, 0)); head.add(box(0.6, 0.06, 0.38, accent, 0, 0.54, 0.48)); }
  const sc = [];
  if (scarf) {
    head.add(box(0.8, 0.16, 0.7, 0xff4d6d, 0, -0.12, 0));
    let parent = head;
    for (let i = 0; i < 3; i++) {
      const s = new THREE.Group(); s.position.set(0.18, i === 0 ? -0.12 : 0, i === 0 ? -0.35 : -0.32);
      s.add(box(0.2, 0.12, 0.34, 0xff4d6d, 0, 0, -0.16)); parent.add(s); sc.push(s); parent = s;
    }
  }
  const limb = (x, y, len, w, color, parent, foot) => {
    const p = new THREE.Group(); p.position.set(x, y, 0); parent.add(p);
    p.add(box(w, len, w, color, 0, -len / 2, 0));
    if (foot) p.add(box(w + 0.04, 0.16, w + 0.22, 0x1d1d28, 0, -len + 0.02, 0.08));
    return p;
  };
  const armL = limb(-0.52, 0.9, 0.78, 0.24, body, torso), armR = limb(0.52, 0.9, 0.78, 0.24, body, torso);
  armL.children[0].material = mat(body); armR.add(box(0.2, 0.2, 0.2, SKIN, 0, -0.82, 0)); armL.add(box(0.2, 0.2, 0.2, SKIN, 0, -0.82, 0));
  const legL = limb(-0.2, 0.02, 1.0, 0.3, pants, hips, true), legR = limb(0.2, 0.02, 1.0, 0.3, pants, hips, true);
  return { g, hips, torso, head, armL, armR, legL, legR, sc };
}
function pose(r, mode, t, opts = {}) {
  // mode: run | idle | wave | cheer | fall | jump
  const s = opts.speed || 11;
  let sw = 0, bob = 0;
  r.g.rotation.set(0, opts.ry || 0, 0); r.torso.rotation.set(0, 0, 0); r.hips.position.y = 1.05;
  r.armL.rotation.set(0, 0, 0); r.armR.rotation.set(0, 0, 0); r.legL.rotation.set(0, 0, 0); r.legR.rotation.set(0, 0, 0); r.head.rotation.set(0, 0, 0);
  if (mode === 'run') {
    sw = Math.sin(t * s); bob = Math.abs(Math.cos(t * s)) * 0.14;
    r.legL.rotation.x = sw * 0.9; r.legR.rotation.x = -sw * 0.9;
    r.armL.rotation.x = -sw * 1.0; r.armR.rotation.x = sw * 1.0;
    r.torso.rotation.x = 0.18; r.hips.position.y = 1.05 + bob;
  } else if (mode === 'idle') {
    r.hips.position.y = 1.05 + Math.sin(t * 2.5) * 0.03; r.armL.rotation.z = -0.1; r.armR.rotation.z = 0.1;
  } else if (mode === 'wave') {
    r.armR.rotation.z = 2.6 + Math.sin(t * 9) * 0.35; r.armL.rotation.z = -0.15; r.hips.position.y = 1.05 + Math.sin(t * 3) * 0.04;
  } else if (mode === 'cheer') {
    const j = Math.abs(Math.sin(t * 6));
    r.armL.rotation.z = -2.7; r.armR.rotation.z = 2.7; r.hips.position.y = 1.05 + j * 0.55;
    r.legL.rotation.x = -j * 0.4; r.legR.rotation.x = -j * 0.4;
  } else if (mode === 'jump') {
    const p = clamp(opts.p ?? 0); const h = Math.sin(p * Math.PI) * 1.6;
    r.hips.position.y = 1.05 + h; r.armL.rotation.z = -2.4; r.armR.rotation.z = 2.4; r.legL.rotation.x = -0.6; r.legR.rotation.x = 0.3;
  } else if (mode === 'fall') {
    const p = clamp(opts.p ?? 0);
    r.g.rotation.x = -easeOut(p * 1.5) * 1.45; r.armL.rotation.x = -2.6; r.armR.rotation.x = -2.6;
    r.legL.rotation.x = 0.5; r.legR.rotation.x = -0.2;
  }
  r.sc.forEach((s, i) => { s.rotation.x = 0.25 + Math.sin(t * 14 + i) * (mode === 'run' ? 0.35 : 0.12); s.rotation.y = Math.sin(t * 9 + i * 1.3) * 0.25; });
}
function makeModbot() {
  const g = new THREE.Group();
  g.add(box(1.3, 1.2, 0.9, 0x5a6b9a, 0, 1.2, 0));
  g.add(box(1.32, 0.2, 0.92, 0x2fe6c0, 0, 0.75, 0));
  const head = new THREE.Mesh(new THREE.IcosahedronGeometry(0.62, 0), mat(0x8ea2d6)); head.position.y = 2.35; g.add(head);
  g.add(box(0.8, 0.22, 0.1, 0x2fe6c0, 0, 2.38, 0.55, 1.2));
  g.add(box(0.06, 0.5, 0.06, 0x8ea2d6, 0, 3.0, 0));
  const ant = new THREE.Mesh(new THREE.OctahedronGeometry(0.14, 0), mat(0xff5fa2, 1.5)); ant.position.y = 3.3; g.add(ant);
  g.add(box(0.35, 0.6, 0.35, 0x3d4a70, -0.32, 0.3, 0)); g.add(box(0.35, 0.6, 0.35, 0x3d4a70, 0.32, 0.3, 0));
  const arm = new THREE.Group(); arm.position.set(0.85, 1.6, 0); g.add(arm);
  arm.add(box(0.28, 0.9, 0.28, 0x5a6b9a, 0, -0.4, 0));
  const stamp = new THREE.Group(); stamp.position.set(0, -0.95, 0.2); arm.add(stamp);
  stamp.add(new THREE.Mesh(new THREE.CylinderGeometry(0.1, 0.1, 0.5, 6), mat(0x7a4a2a)));
  const st = box(0.6, 0.18, 0.6, 0x16a34a, 0, -0.32, 0); stamp.add(st);
  g.add(box(0.28, 0.9, 0.28, 0x5a6b9a, -0.85, 1.2, 0));
  return { g, arm, head, ant };
}

// ---------------------------------------------------------------- environment pieces
function tree(x, z, s = 1, c = 0x2fae6a) {
  const g = new THREE.Group(); g.position.set(x, 0, z); g.scale.setScalar(s);
  g.add(box(0.35, 1, 0.35, 0x6b4a2e, 0, 0.5, 0));
  const c1 = new THREE.Mesh(new THREE.ConeGeometry(1.1, 1.8, 6), mat(c)); c1.position.y = 1.7; g.add(c1);
  const c2 = new THREE.Mesh(new THREE.ConeGeometry(0.8, 1.4, 6), mat(c)); c2.position.y = 2.5; g.add(c2);
  return g;
}
function island(r, seed, trees = 3) {
  const R = rng(seed); const g = new THREE.Group();
  const top = new THREE.Mesh(new THREE.CylinderGeometry(r, r * 0.92, 0.8, 7), mat(0x45c46e)); top.position.y = -0.4; g.add(top);
  const rock = new THREE.Mesh(new THREE.ConeGeometry(r * 0.9, r * 1.6, 7), mat(0x6a4a8a)); rock.rotation.x = Math.PI; rock.position.y = -0.8 - r * 0.8; g.add(rock);
  for (let i = 0; i < trees; i++) { const a = R() * Math.PI * 2, d = r * (0.45 + R() * 0.4); g.add(tree(Math.cos(a) * d, Math.sin(a) * d, 0.7 + R() * 0.5, R() > 0.5 ? 0x2fae6a : 0x23966a)); }
  return g;
}
function cloud(seed) {
  const R = rng(seed); const g = new THREE.Group();
  for (let i = 0; i < 4; i++) { const m = new THREE.Mesh(new THREE.IcosahedronGeometry(1 + R() * 1.2, 0), mat(0xffffff)); m.position.set(i * 1.4 - 2, R() * 0.6, R() * 0.8); g.add(m); }
  return g;
}
function confetti(n, seed, colors) {
  const geo = new THREE.BoxGeometry(0.18, 0.18, 0.05);
  const g = new THREE.Group(); const R = rng(seed); const parts = [];
  for (let i = 0; i < n; i++) {
    const m = new THREE.Mesh(geo, mat(colors[i % colors.length], 0.4)); g.add(m);
    parts.push({ m, vx: (R() - 0.5) * 9, vy: 6 + R() * 7, vz: (R() - 0.5) * 6, rx: R() * 10, ry: R() * 10 });
  }
  g.userData.update = (lt) => parts.forEach((p) => {
    const t = Math.max(0, lt); p.m.visible = lt > 0;
    p.m.position.set(p.vx * t, 1 + p.vy * t - 6 * t * t, p.vz * t); p.m.rotation.set(p.rx * t, p.ry * t, 0);
  });
  return g;
}
function stopwatch() {
  const g = new THREE.Group();
  const ring = new THREE.Mesh(new THREE.TorusGeometry(3, 0.75, 6, 14), mat(0xb6a7ff)); g.add(ring);
  const face = new THREE.Mesh(new THREE.CylinderGeometry(2.4, 2.4, 0.4, 14), mat(0x1a1240)); face.rotation.x = Math.PI / 2; g.add(face);
  g.add(box(1.4, 0.7, 0.8, 0x2fe6c0, 0, 4.1, 0, 0.3));
  g.add(box(0.5, 0.6, 0.5, 0x7c5cff, 0, 3.6, 0));
  const chev = new THREE.Group(); g.add(chev); chev.position.z = 0.3;
  const a = box(1.9, 0.5, 0.3, 0x2fe6c0, 0, 0.55, 0, 0.6); a.rotation.z = -0.62; a.position.x = 0.1; chev.add(a);
  const b = box(1.9, 0.5, 0.3, 0x2fe6c0, 0, -0.55, 0, 0.6); b.rotation.z = 0.62; b.position.x = 0.1; chev.add(b);
  g.add(box(1.4, 0.35, 0.3, 0x7c5cff, -4.3, 0.5, 0)); g.add(box(1.9, 0.35, 0.3, 0x7c5cff, -4.6, -0.4, 0));
  return g;
}
function track(len, lanes = 1, color = 0x2a1f5a) {
  const g = new THREE.Group(); const w = 3 * lanes;
  g.add(box(w, 0.4, len, color, 0, -0.2, -len / 2 + 10));
  g.add(box(0.2, 0.42, len, 0x7c5cff, -w / 2, -0.18, -len / 2 + 10, 0.6));
  g.add(box(0.2, 0.42, len, 0x7c5cff, w / 2, -0.18, -len / 2 + 10, 0.6));
  for (let l = 1; l < lanes; l++) g.add(box(0.08, 0.42, len, 0x8f86c9, -w / 2 + l * 3, -0.18, -len / 2 + 10));
  const stripes = new THREE.Group(); g.add(stripes);
  for (let i = 0; i < len / 4; i++) stripes.add(box(0.3, 0.42, 1.2, 0xffffff, 0, -0.17, 10 - i * 4, 0.2));
  g.userData.stripes = stripes; return g;
}
function gate(color) {
  const g = new THREE.Group();
  const p = 0x3b2f73;
  g.add(box(0.5, 4, 0.5, p, -2.2, 2, 0)); g.add(box(0.5, 4, 0.5, p, 2.2, 2, 0));
  const beam = box(5, 0.7, 0.6, color, 0, 4.1, 0, 0.3); g.add(beam); g.userData.beam = beam; return g;
}
function gem(color, s = 1) { const m = new THREE.Mesh(new THREE.OctahedronGeometry(s, 0), mat(color, 0.35)); return m; }

// ---------------------------------------------------------------- scenes
const groups = {};
function add(id, g) { groups[id] = g; g.visible = false; scene.add(g); }
const clouds = new THREE.Group(); scene.add(clouds);
for (let i = 0; i < 9; i++) { const c = cloud(100 + i); const R = rng(200 + i); c.position.set((R() - 0.5) * 120, 14 + R() * 18, -40 - R() * 70); c.scale.setScalar(1 + R()); clouds.add(c); }

// hook: runner sprinting at the camera, coins flying past
const hook = new THREE.Group();
const hookTrack = track(160); hook.add(hookTrack);
const runa = makeRunner({ body: 0x7c5cff, accent: 0x2fe6c0 }); hook.add(runa.g);
const hookIslands = [island(6, 1, 4), island(4, 2, 2), island(8, 3, 5), island(5, 4, 3)];
hookIslands.forEach((is, i) => { is.position.set(i % 2 ? 16 : -17, -2 + i * 0.6, -18 - i * 22); hook.add(is); });
const hookCoins = [];
for (let i = 0; i < 10; i++) { const c = gem(0xffc145, 0.35); hook.add(c); hookCoins.push(c); }
add('hook', hook);

// title: giant stopwatch above an island, sparkles orbiting
const title = new THREE.Group();
const sw = stopwatch(); sw.position.set(0, 9, 0); title.add(sw);
const tIsland = island(7, 7, 4); title.add(tIsland);
const tRuna = makeRunner({ body: 0x7c5cff, accent: 0x2fe6c0 }); tRuna.g.position.set(0, 0, 2); title.add(tRuna.g);
const sparkles = []; for (let i = 0; i < 14; i++) { const s = gem(i % 2 ? 0x2fe6c0 : 0xff5fa2, 0.25); title.add(s); sparkles.push(s); }
add('title', title);

// podium: three runners drop onto 1-2-3 blocks, confetti
const podium = new THREE.Group();
const pIsland = island(9, 11, 5); podium.add(pIsland);
const blocks = [[0, 3.0, 0xffc145], [-2.6, 2.0, 0xc9d2e3], [2.6, 1.4, 0xd88b4f]];
blocks.forEach(([x, h, c]) => podium.add(box(2.4, h, 2.4, c, x, h / 2, 0)));
podium.add(box(0.6, 1.2, 0.2, 0x8a6a10, 0, 2.0, 1.21)); // "1" plaque
const pr = [makeRunner({ body: 0x7c5cff, accent: 0x2fe6c0 }), makeRunner({ body: 0x2f80ff, accent: 0xffffff, hair: 0x111111 }), makeRunner({ body: 0xff7a45, accent: 0xffc145, hair: 0x8a3b12, cap: false })];
pr.forEach((r) => podium.add(r.g));
const pConf = confetti(70, 5, [0xffc145, 0x2fe6c0, 0xff5fa2, 0x7c5cff, 0xffffff]); pConf.position.set(0, 3, 0); podium.add(pConf);
add('podium', podium);

// timer: third-person run through split gates
const timer = new THREE.Group();
const tTrack = track(220); timer.add(tTrack);
const tr = makeRunner({ body: 0x7c5cff, accent: 0x2fe6c0 }); timer.add(tr.g);
const gates = [0, 1, 2, 3, 4].map((i) => { const g = gate(0x7c5cff); g.position.z = -12 - i * 12; timer.add(g); return g; });
[island(7, 21, 4), island(5, 22, 3), island(9, 23, 5), island(6, 24, 3)].forEach((is, i) => { is.position.set(i % 2 ? 15 : -15, -3, -20 - i * 18); timer.add(is); });
add('timer', timer);

// gold: spinning gold gem, burst, cheering runner
const gold = new THREE.Group();
const gGem = gem(0xffc145, 2.2); gGem.position.y = 5; gold.add(gGem);
const gIsland = island(6, 31, 3); gold.add(gIsland);
const gr = makeRunner({ body: 0x7c5cff, accent: 0x2fe6c0 }); gr.g.position.set(0, 0, 2.5); gold.add(gr.g);
const gConf = confetti(80, 9, [0xffc145, 0xffe08a, 0xf5b800, 0xffffff]); gConf.position.set(0, 4, 0); gold.add(gConf);
add('gold', gold);

// stats: bar chart rising, runner climbing the bars
const stats = new THREE.Group();
const sIsland = island(10, 41, 2); stats.add(sIsland);
const bars = [1.2, 2.2, 3.0, 3.8, 4.8].map((h, i) => { const b = box(1.4, 1, 1.4, [0x7c5cff, 0x6a6cff, 0x4f8cff, 0x2fb8e0, 0x2fe6c0][i], -4 + i * 2, 0, 0); b.userData.h = h; stats.add(b); return b; });
const sr = makeRunner({ body: 0x7c5cff, accent: 0x2fe6c0 }); stats.add(sr.g);
add('stats', stats);

// race: 4 lanes, one runner trips (DNF)
const race = new THREE.Group();
const rTrack = track(240, 4, 0x2a1f5a); race.add(rTrack);
const racers = [
  makeRunner({ body: 0x7c5cff, accent: 0x2fe6c0 }), makeRunner({ body: 0x2f80ff, accent: 0xffffff, hair: 0x111111 }),
  makeRunner({ body: 0xff5fa2, accent: 0xffc145, hair: 0xffd27a, cap: false }), makeRunner({ body: 0xff7a45, accent: 0xffc145, hair: 0x8a3b12, cap: false }),
];
racers.forEach((r, i) => { r.g.position.x = -4.5 + i * 3; race.add(r.g); });
[island(7, 51, 4), island(6, 52, 3), island(8, 53, 4)].forEach((is, i) => { is.position.set(i % 2 ? 18 : -18, -3, -25 - i * 22); race.add(is); });
add('race', race);

// mod: Modbot stamping run cards
const mod = new THREE.Group();
const mIsland = island(8, 61, 3); mod.add(mIsland);
mod.add(box(5, 1.2, 2.4, 0x6b4a2e, 0, 0.6, 1.4));
const bot = makeModbot(); bot.g.position.set(-0.6, 0, -0.2); mod.add(bot.g);
const cards = [0, 1, 2].map((i) => { const c = box(1.2, 0.08, 1.6, 0xe9e6ff, -1.6 + i * 1.6, 1.25, 1.6); mod.add(c); return c; });
const checks = [0, 1, 2].map((i) => { const c = confetti(18, 70 + i, [0x22c55e, 0x2fe6c0, 0xffffff]); c.position.set(-1.6 + i * 1.6, 1.3, 1.6); mod.add(c); return c; });
add('mod', mod);

// outro: everyone celebrating under the stopwatch
const outro = new THREE.Group();
const oIsland = island(10, 81, 6); outro.add(oIsland);
const oSw = stopwatch(); oSw.position.set(0, 10, -4); oSw.scale.setScalar(0.9); outro.add(oSw);
const crew = [makeRunner({ body: 0x7c5cff, accent: 0x2fe6c0 }), makeRunner({ body: 0x2f80ff, accent: 0xffffff, hair: 0x111111 }), makeRunner({ body: 0xff5fa2, accent: 0xffc145, hair: 0xffd27a, cap: false }), makeRunner({ body: 0xff7a45, accent: 0xffc145, hair: 0x8a3b12, cap: false })];
crew.forEach((r, i) => { r.g.position.set(-4.5 + i * 3, 0, 2 + (i % 2) * 0.8); outro.add(r.g); });
const oBot = makeModbot(); oBot.g.position.set(6.5, 0, 0); oBot.g.scale.setScalar(0.85); outro.add(oBot.g);
const oConf = confetti(90, 13, [0xffc145, 0x2fe6c0, 0xff5fa2, 0x7c5cff, 0xffffff]); oConf.position.set(0, 4, 0); outro.add(oConf);
add('outro', outro);

// ---------------------------------------------------------------- per-scene animation
function look(x, y, z, tx, ty, tz, offsetY = 0) {
  camera.position.set(x, y, z); camera.lookAt(tx, ty, tz);
  if (offsetY) camera.setViewOffset(W, H, 0, offsetY * H, W, H); else camera.clearViewOffset();
}
function setSky(k) { scene.background = SKIES[k]; scene.fog.color.setHex(FOGS[k]); }
const UP = 0.26; // with a phone overlay the 3D subject sits in the top part of the frame

const animate = {
  hook(lt, s) {
    setSky('dusk');
    const speed = 16; hookTrack.userData.stripes.position.z = -((lt * speed) % 4);
    const jp = (lt - s.events.jump) / 0.7;
    if (jp > 0 && jp < 1) pose(runa, 'jump', lt, { p: jp, ry: 0 }); else pose(runa, 'run', lt, { ry: 0 });
    runa.g.rotation.y = 0; // facing camera (+z)
    hookIslands.forEach((is, i) => { is.position.z = 10 - ((i * 22 + lt * speed) % 88); });
    hookCoins.forEach((c, i) => { const R = rng(300 + i); const z = 12 - ((lt * speed + i * 9) % 70); c.position.set((R() - 0.5) * 5, 1 + R() * 2.5, z); c.rotation.y = lt * 4 + i; });
    const d = 7 - lt * 0.9;
    look(Math.sin(lt * 0.7) * 1.5, 2.2 + lt * 0.15, d, 0, 1.6, 0);
  },
  title(lt) {
    setSky('night');
    sw.rotation.y = Math.sin(lt * 1.2) * 0.3; sw.position.y = 9 + Math.sin(lt * 2) * 0.3;
    const sIn = easeOutBack(lt / 0.9); sw.scale.setScalar(Math.max(0.01, sIn));
    pose(tRuna, lt < 1.4 ? 'idle' : 'wave', lt);
    sparkles.forEach((s, i) => { const a = lt * 1.3 + (i / sparkles.length) * Math.PI * 2; s.position.set(Math.cos(a) * 5.5, 9 + Math.sin(a * 2) * 1.5, Math.sin(a) * 5.5); s.rotation.y = lt * 3; });
    const a = Math.sin(lt * 0.5) * 0.35; look(Math.sin(a) * 19, 6.5 + lt * 0.35, Math.cos(a) * 19, 0, 6.2, 0);
  },
  podium(lt, s) {
    setSky('dusk');
    const slots = [[0, 3.0], [-2.6, 2.0], [2.6, 1.4]];
    pr.forEach((r, i) => {
      const t0 = s.events.landings[i]; const p = (lt - (t0 - 0.45)) / 0.45;
      const [x, h] = slots[i];
      const y = p < 1 ? h + (1 - easeOut(p)) * 12 : h;
      r.g.position.set(x, y, 0);
      if (lt > s.events.confetti && i === 0) pose(r, 'cheer', lt); else if (lt > t0) pose(r, i === 0 ? 'wave' : 'idle', lt); else pose(r, 'jump', lt, { p: 0.5 });
    });
    pConf.userData.update(lt - s.events.confetti);
    const a = -0.35 + lt * 0.1; look(Math.sin(a) * 17, 6.5, Math.cos(a) * 17, 0, 3.4, 0, UP);
  },
  timer(lt, s) {
    setSky('dusk');
    const speed = 10; const z = -lt * speed; tr.g.position.set(0, 0, z); tr.g.rotation.y = Math.PI; pose(tr, 'run', lt, { ry: Math.PI });
    gates.forEach((g, i) => {
      const passed = lt >= (s.events.passes[i] ?? 99);
      const flash = passed && lt - s.events.passes[i] < 0.25;
      g.userData.beam.material = mat(passed ? (flash ? 0x9dffc8 : 0x22c55e) : 0x7c5cff, passed ? 0.6 : 0.3);
      g.position.z = -(s.events.passes[i] ?? (6 + i)) * speed;
    });
    look(3.5, 6, z + 12, 0, 2, z - 6, UP);
  },
  gold(lt, s) {
    setSky('night');
    gGem.rotation.y = lt * 3; gGem.rotation.x = Math.sin(lt * 2) * 0.3;
    const pop = easeOutBack((lt - 0.05) / 0.4); gGem.scale.setScalar(Math.max(0.01, pop) * (1 + Math.sin(lt * 10) * 0.04));
    gConf.userData.update(lt - s.events.burst);
    pose(gr, lt > s.events.burst ? 'cheer' : 'idle', lt);
    look(Math.sin(lt * 0.4) * 3, 4.2, 11 - lt * 0.6, 0, 3.8, 0);
  },
  stats(lt, s) {
    setSky('day');
    bars.forEach((b, i) => { const p = easeOutBack((lt - s.events.bars[i]) / 0.5); const h = Math.max(0.01, p * b.userData.h); b.scale.y = h; b.position.y = h / 2; });
    // runner hops from bar to bar
    const hop = clamp((lt - 1.8) / 2.2) * 4; const i = Math.min(4, Math.floor(hop)); const f = hop - i;
    const h0 = bars[i].userData.h, h1 = bars[Math.min(4, i + 1)].userData.h;
    const x = -4 + (i + (i < 4 ? f : 0)) * 2; const y = (i < 4 ? h0 + (h1 - h0) * f + Math.sin(f * Math.PI) * 1.2 : h0);
    sr.g.position.set(lt < 1.8 ? -6 : x, lt < 1.8 ? 0 : y, 0);
    pose(sr, lt > 4.0 ? 'cheer' : lt < 1.8 ? 'idle' : 'jump', lt, { p: f, ry: 0.4 });
    look(3.5, 7.5, 18, 0, 3.4, 0, UP);
  },
  race(lt, s) {
    setSky('dusk');
    const speed = 11; rTrack.userData.stripes.position.z = (lt * speed) % 4;
    const off = [0, 0.6, 99, 1.1];
    racers.forEach((r, i) => {
      if (i === 2 && lt > s.events.trip) {
        const p = (lt - s.events.trip) / 0.8; r.g.position.z = easeOut(p) * 2 + (lt - s.events.trip) * speed * 0.9; pose(r, 'fall', lt, { p });
        r.g.position.y = 0.3;
      } else {
        r.g.position.z = Math.sin(lt * 1.3 + i * 2) * 0.6 - (off[i] === 99 ? 0 : off[i]); r.g.position.y = 0;
        pose(r, 'run', lt + i * 0.37, { ry: Math.PI, speed: 11 + i });
      }
      r.g.rotation.y = Math.PI;
    });
    look(9, 7.5, -13, 0, 1.2, 1, UP);
  },
  mod(lt, s) {
    setSky('night');
    const st = s.events.stamps; let k = -1; st.forEach((t, i) => { if (lt >= t - 0.45) k = i; });
    const dt = k >= 0 ? lt - (st[k] - 0.45) : 99;
    const down = dt < 0.45 ? easeOut(dt / 0.45) : dt < 0.9 ? 1 - easeOut((dt - 0.45) / 0.45) : 0;
    const targetX = k >= 0 ? -1.6 + k * 1.6 : -1.6;
    bot.g.position.x = targetX - 0.85; bot.arm.rotation.x = -0.9 + down * 0.9; bot.arm.position.y = 1.6 + (1 - down) * 0.4;
    bot.head.rotation.y = Math.sin(lt * 2) * 0.3; bot.ant.scale.setScalar(1 + Math.sin(lt * 8) * 0.25);
    cards.forEach((c, i) => { c.material = mat(lt >= st[i] ? 0x22c55e : 0xe9e6ff, lt >= st[i] ? 0.25 : 0); });
    checks.forEach((c, i) => c.userData.update((lt - st[i]) * 0.8));
    look(0.5, 7, 13, 0, 2.4, 0.6, UP);
  },
  outro(lt) {
    setSky('night');
    oSw.rotation.y = lt * 0.8; oSw.position.y = 10 + Math.sin(lt * 2) * 0.3;
    crew.forEach((r, i) => pose(r, (i + Math.floor(lt * 1.2)) % 2 ? 'cheer' : 'wave', lt + i * 0.4));
    oBot.head.rotation.y = Math.sin(lt * 3) * 0.5; oBot.arm.rotation.z = Math.sin(lt * 9) * 0.6 - 0.3;
    oConf.userData.update((lt % 2.6) - 0.2);
    const pull = easeOut(lt / 6.5); look(Math.sin(lt * 0.3) * 4, 5 + pull * 6, 12 + pull * 14, 0, 6 + pull * 1.5, 0);
  },
};

window.renderAt = (t) => {
  const s = TL.scenes.findLast((sc) => t >= sc.start) || TL.scenes[0];
  const lt = t - s.start;
  Object.entries(groups).forEach(([id, g]) => { g.visible = id === s.id; });
  clouds.children.forEach((c, i) => { c.position.x = ((c.userData.x0 ??= c.position.x) + t * (0.6 + i * 0.1) + 60) % 120 - 60; });
  animate[s.id](lt, s);
  renderer.render(scene, camera);
  return renderer.domElement.toDataURL('image/png');
};
window.ready = true;
