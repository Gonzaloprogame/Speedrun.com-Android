import { Audio } from "@remotion/media";
import { AbsoluteFill, CanvasImage, Easing, interpolate, Sequence, staticFile, useCurrentFrame } from "remotion";
import { Headline } from "../components/Text";
import { C, scene } from "../theme";
import { Voice } from "./common";

/** The shareable PB card (always labelled as a local result, not an official record). */
export const CardScene: React.FC = () => {
  const s = scene("card");
  const frame = useCurrentFrame();
  const at = s.wordFrames.tarjeta ?? 30;
  const W = 760, H = Math.round((W * 1350) / 1080);
  return (
    <AbsoluteFill style={{ background: "radial-gradient(circle at 50% 45%,#3b1e5e,#0C0E14 70%)" }}>
      <Headline text={s.headline} color={C.teal} />
      <div style={{ position: "absolute", left: (1080 - W) / 2, top: 560, width: W, height: H, borderRadius: 28, overflow: "hidden", boxShadow: `0 30px 90px rgba(0,0,0,0.7), 0 0 80px ${C.amber}55`,
        translate: `0px ${interpolate(frame, [at - 14, at], [900, 0], { extrapolateLeft: "clamp", extrapolateRight: "clamp", easing: Easing.out(Easing.back(1.2)) })}px`,
        rotate: `${interpolate(frame, [at - 14, at + 10], [8, -2], { extrapolateLeft: "clamp", extrapolateRight: "clamp" })}deg` }}>
        <CanvasImage src={staticFile("screens/pb_card.png")} style={{ width: W, height: H }} />
        {/* shine sweep */}
        <div style={{ position: "absolute", top: -200, bottom: -200, width: 160, background: "linear-gradient(90deg,transparent,rgba(255,255,255,0.35),transparent)", rotate: "20deg",
          left: interpolate(frame, [at + 4, at + 26], [-300, W + 200], { extrapolateLeft: "clamp", extrapolateRight: "clamp" }) }} />
      </div>
      <Sequence from={at} durationInFrames={30} layout="none"><Audio src={staticFile("sfx/shutter-modern.wav")} volume={0.8} /></Sequence>
      <Voice id="card" />
    </AbsoluteFill>
  );
};
