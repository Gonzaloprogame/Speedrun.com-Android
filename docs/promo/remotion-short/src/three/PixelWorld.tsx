// @ts-nocheck
import { ThreeCanvas } from "@remotion/three";
import { useThree } from "@react-three/fiber";
import { useMemo } from "react";
import { useCurrentFrame, useVideoConfig } from "remotion";
import * as THREE from "three";
import { cloud, confetti, easeOut, gem, island, makeRunner, pose, rng, stopwatch, track } from "./world";

/** Size of one "pixel": the 3D world renders at 1/PIX resolution and is upscaled without smoothing. */
const PIX = 5;

const Lights: React.FC<{ fog: number }> = ({ fog }) => {
  const scene = useThree((s) => s.scene);
  useMemo(() => { scene.fog = new THREE.Fog(fog, 40, 140); }, [scene, fog]);
  return (
    <>
      <hemisphereLight args={[0xcfe0ff, 0x45305e, 1.25]} />
      <directionalLight position={[12, 22, 14]} intensity={2.2} color={0xfff0d0} />
    </>
  );
};

const Camera: React.FC<{ p: [number, number, number]; target: [number, number, number] }> = ({ p, target }) => {
  const camera = useThree((s) => s.camera);
  camera.position.set(...p);
  camera.lookAt(...target);
  camera.updateProjectionMatrix();
  return null;
};

/** Runa sprinting towards the camera on a floating track, coins and islands flying past. */
const RunScene: React.FC<{ t: number }> = ({ t }) => {
  const o = useMemo(() => {
    const root = new THREE.Group();
    const tr = track(160); root.add(tr);
    const runner = makeRunner({ body: 0x7c5cff, accent: 0x2fe6c0 }); root.add(runner.g);
    const isl = [island(6, 1, 4), island(4, 2, 2), island(8, 3, 5), island(5, 4, 3)];
    isl.forEach((is, i) => { is.position.x = i % 2 ? 16 : -17; is.position.y = -2 + i * 0.6; root.add(is); });
    const coins = Array.from({ length: 10 }, () => { const c = gem(0xffc145, 0.35); root.add(c); return c; });
    const clouds = Array.from({ length: 6 }, (_, i) => { const c = cloud(100 + i); const R = rng(200 + i); c.position.set((R() - 0.5) * 90, 12 + R() * 14, -40 - R() * 60); root.add(c); return c; });
    return { root, tr, runner, isl, coins, clouds };
  }, []);
  const speed = 16;
  o.tr.userData.stripes.position.z = -((t * speed) % 4);
  pose(o.runner, "run", t, { ry: 0 });
  o.isl.forEach((is, i) => { is.position.z = 10 - ((i * 22 + t * speed) % 88); });
  o.coins.forEach((c, i) => { const R = rng(300 + i); c.position.set((R() - 0.5) * 5, 1 + R() * 2.5, 12 - ((t * speed + i * 9) % 70)); c.rotation.y = t * 4 + i; });
  o.clouds.forEach((c, i) => { c.position.x = ((c.userData.x0 ??= c.position.x) + t * (0.8 + i * 0.1) + 45) % 90 - 45; });
  return (
    <>
      <Camera p={[Math.sin(t * 0.7) * 1.5, 2.3, 7]} target={[0, 1.6, 0]} />
      <primitive object={o.root} />
    </>
  );
};

/** The whole crew celebrating on an island under the giant stopwatch. */
const CrewScene: React.FC<{ t: number }> = ({ t }) => {
  const o = useMemo(() => {
    const root = new THREE.Group();
    root.add(island(10, 81, 6));
    const sw = stopwatch(); sw.position.set(0, 10, -4); sw.scale.setScalar(0.9); root.add(sw);
    const crew = [
      makeRunner({ body: 0x7c5cff, accent: 0x2fe6c0 }), makeRunner({ body: 0x2f80ff, accent: 0xffffff, hair: 0x111111 }),
      makeRunner({ body: 0xff5fa2, accent: 0xffc145, hair: 0xffd27a, cap: false }), makeRunner({ body: 0xff7a45, accent: 0xffc145, hair: 0x8a3b12, cap: false }),
    ];
    crew.forEach((r, i) => { r.g.position.set(-4.5 + i * 3, 0, 2 + (i % 2) * 0.8); root.add(r.g); });
    const conf = confetti(90, 13, [0xffc145, 0x2fe6c0, 0xff5fa2, 0x7c5cff, 0xffffff]); conf.position.set(0, 4, 0); root.add(conf);
    return { root, sw, crew, conf };
  }, []);
  o.sw.rotation.y = Math.sin(t * 1.1) * 0.35; o.sw.position.y = 10 + Math.sin(t * 2) * 0.3;
  o.crew.forEach((r, i) => pose(r, (i + Math.floor(t * 1.2)) % 2 ? "cheer" : "wave", t + i * 0.4));
  o.conf.userData.update((t % 2.6) - 0.2);
  const pull = easeOut(t / 4);
  return (
    <>
      <Camera p={[Math.sin(t * 0.3) * 4, 6 + pull * 3, 16 + pull * 6]} target={[0, 5.5, 0]} />
      <primitive object={o.root} />
    </>
  );
};

export const PixelWorld: React.FC<{ variant: "run" | "crew"; width: number; height: number; timeOffset?: number }> = ({ variant, width, height, timeOffset = 0 }) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const t = frame / fps + timeOffset;
  const w = Math.round(width / PIX);
  const h = Math.round(height / PIX);
  return (
    <div style={{ position: "absolute", inset: 0, width, height, overflow: "hidden", background: "linear-gradient(180deg,#1b1040 0%,#5b2a86 45%,#e0568f 75%,#ffb36b 100%)" }}>
      <style>{"canvas{image-rendering:pixelated}"}</style>
      <div style={{ width: w, height: h, scale: `${PIX}`, transformOrigin: "0 0" }}>
        <ThreeCanvas width={w} height={h} gl={{ antialias: false, alpha: true }} camera={{ fov: 52, near: 0.1, far: 400 }}>
          <Lights fog={0xe0739a} />
          {variant === "run" ? <RunScene t={t} /> : <CrewScene t={t} />}
        </ThreeCanvas>
      </div>
    </div>
  );
};
