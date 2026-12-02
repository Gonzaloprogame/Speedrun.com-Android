// @ts-nocheck
// Low-poly builders shared with docs/promo/tiktok/scene.js (original characters and props).
// Everything is a pure function of time: Remotion drives it with useCurrentFrame().
import * as THREE from "three";

// ---------------------------------------------------------------- helpers
export function rng(seed) { // mulberry32
  return () => { seed |= 0; seed = (seed + 0x6D2B79F5) | 0; let t = Math.imul(seed ^ (seed >>> 15), 1 | seed); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
}
const mats = new Map();
export function mat(color, emissive = 0) {
  const k = color + ':' + emissive;
  if (!mats.has(k)) mats.set(k, new THREE.MeshLambertMaterial({ color, flatShading: true, emissive: emissive ? color : 0x000000, emissiveIntensity: emissive }));
  return mats.get(k);
}
export function box(w, h, d, color, x = 0, y = 0, z = 0, em = 0) {
  const m = new THREE.Mesh(new THREE.BoxGeometry(w, h, d), mat(color, em));
  m.position.set(x, y, z); return m;
}
export const clamp = (v, a = 0, b = 1) => Math.min(b, Math.max(a, v));
export const easeOut = (t) => 1 - Math.pow(1 - clamp(t), 3);
export const easeOutBack = (t) => { t = clamp(t); const c1 = 1.9, c3 = c1 + 1; return 1 + c3 * Math.pow(t - 1, 3) + c1 * Math.pow(t - 1, 2); };

// ---------------------------------------------------------------- characters
export const SKIN = 0xf2c7a0;
export function makeRunner({ body, accent, pants = 0x2b2f4a, hair = 0x3a2416, cap = true, scarf = true }) {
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
export function pose(r, mode, t, opts = {}) {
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
export function makeModbot() {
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
export function tree(x, z, s = 1, c = 0x2fae6a) {
  const g = new THREE.Group(); g.position.set(x, 0, z); g.scale.setScalar(s);
  g.add(box(0.35, 1, 0.35, 0x6b4a2e, 0, 0.5, 0));
  const c1 = new THREE.Mesh(new THREE.ConeGeometry(1.1, 1.8, 6), mat(c)); c1.position.y = 1.7; g.add(c1);
  const c2 = new THREE.Mesh(new THREE.ConeGeometry(0.8, 1.4, 6), mat(c)); c2.position.y = 2.5; g.add(c2);
  return g;
}
export function island(r, seed, trees = 3) {
  const R = rng(seed); const g = new THREE.Group();
  const top = new THREE.Mesh(new THREE.CylinderGeometry(r, r * 0.92, 0.8, 7), mat(0x45c46e)); top.position.y = -0.4; g.add(top);
  const rock = new THREE.Mesh(new THREE.ConeGeometry(r * 0.9, r * 1.6, 7), mat(0x6a4a8a)); rock.rotation.x = Math.PI; rock.position.y = -0.8 - r * 0.8; g.add(rock);
  for (let i = 0; i < trees; i++) { const a = R() * Math.PI * 2, d = r * (0.45 + R() * 0.4); g.add(tree(Math.cos(a) * d, Math.sin(a) * d, 0.7 + R() * 0.5, R() > 0.5 ? 0x2fae6a : 0x23966a)); }
  return g;
}
export function cloud(seed) {
  const R = rng(seed); const g = new THREE.Group();
  for (let i = 0; i < 4; i++) { const m = new THREE.Mesh(new THREE.IcosahedronGeometry(1 + R() * 1.2, 0), mat(0xffffff)); m.position.set(i * 1.4 - 2, R() * 0.6, R() * 0.8); g.add(m); }
  return g;
}
export function confetti(n, seed, colors) {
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
export function stopwatch() {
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
export function track(len, lanes = 1, color = 0x2a1f5a) {
  const g = new THREE.Group(); const w = 3 * lanes;
  g.add(box(w, 0.4, len, color, 0, -0.2, -len / 2 + 10));
  g.add(box(0.2, 0.42, len, 0x7c5cff, -w / 2, -0.18, -len / 2 + 10, 0.6));
  g.add(box(0.2, 0.42, len, 0x7c5cff, w / 2, -0.18, -len / 2 + 10, 0.6));
  for (let l = 1; l < lanes; l++) g.add(box(0.08, 0.42, len, 0x8f86c9, -w / 2 + l * 3, -0.18, -len / 2 + 10));
  const stripes = new THREE.Group(); g.add(stripes);
  for (let i = 0; i < len / 4; i++) stripes.add(box(0.3, 0.42, 1.2, 0xffffff, 0, -0.17, 10 - i * 4, 0.2));
  g.userData.stripes = stripes; return g;
}
export function gate(color) {
  const g = new THREE.Group();
  const p = 0x3b2f73;
  g.add(box(0.5, 4, 0.5, p, -2.2, 2, 0)); g.add(box(0.5, 4, 0.5, p, 2.2, 2, 0));
  const beam = box(5, 0.7, 0.6, color, 0, 4.1, 0, 0.3); g.add(beam); g.userData.beam = beam; return g;
}
export function gem(color, s = 1) { const m = new THREE.Mesh(new THREE.OctahedronGeometry(s, 0), mat(color, 0.35)); return m; }

