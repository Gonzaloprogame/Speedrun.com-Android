import { Easing, interpolate, useCurrentFrame } from "remotion";
import { C, MONO, SANS } from "../theme";

/** Big headline in the top safe area (below the platform UI). Pops in within a few frames. */
export const Headline: React.FC<{ text: string; color?: string; top?: number; size?: number; delay?: number }> = ({ text, color = C.text, top = 345, size = 92, delay = 0 }) => {
  const frame = useCurrentFrame();
  return (
    <div style={{ position: "absolute", left: 80, right: 80, top, textAlign: "center", fontFamily: SANS, fontWeight: 700, fontSize: size, lineHeight: 1.02, color, letterSpacing: -1,
      WebkitTextStroke: "14px #000", paintOrder: "stroke fill",
      scale: interpolate(frame, [delay, delay + 6], [0.6, 1], { extrapolateLeft: "clamp", extrapolateRight: "clamp", easing: Easing.out(Easing.back(2)) }),
      opacity: interpolate(frame, [delay, delay + 3], [0, 1], { extrapolateLeft: "clamp", extrapolateRight: "clamp" }) }}>
      {text}
    </div>
  );
};

/** Arcade-style number/word that pops and floats up (split deltas, "¡ORO!", "¡PB!"). */
export const Pop: React.FC<{ text: string; at: number; x: number; y: number; color?: string; size?: number; hold?: number }> = ({ text, at, x, y, color = C.green, size = 120, hold = 26 }) => {
  const frame = useCurrentFrame();
  const p = frame - at;
  if (p < 0 || p > hold + 10) return null;
  return (
    <div style={{ position: "absolute", left: x, top: y, fontFamily: MONO, fontWeight: 800, fontSize: size, color, WebkitTextStroke: "12px #000", paintOrder: "stroke fill", whiteSpace: "nowrap",
      translate: `-50% ${interpolate(p, [0, hold + 10], [0, -90])}px`,
      scale: interpolate(p, [0, 5, 9], [0.3, 1.25, 1], { extrapolateRight: "clamp", easing: Easing.out(Easing.cubic) }),
      opacity: interpolate(p, [hold, hold + 10], [1, 0], { extrapolateLeft: "clamp", extrapolateRight: "clamp" }) }}>
      {text}
    </div>
  );
};
