import { CanvasImage, Easing, interpolate, staticFile, useCurrentFrame } from "remotion";
import { C } from "../theme";

/** App screenshot inside a phone frame. [pressAt] animates the volume-up button being pressed. */
export const Phone: React.FC<{ src: string; width?: number; pressAt?: number; children?: React.ReactNode }> = ({ src, width = 430, pressAt, children }) => {
  const frame = useCurrentFrame();
  const screenH = width * 2;
  const press = pressAt === undefined ? 0 : interpolate(frame, [pressAt - 4, pressAt, pressAt + 6], [0, 1, 0], { extrapolateLeft: "clamp", extrapolateRight: "clamp" });
  const hint = pressAt === undefined ? 0 : interpolate(frame, [pressAt - 18, pressAt - 10, pressAt + 10, pressAt + 22], [0, 1, 1, 0], { extrapolateLeft: "clamp", extrapolateRight: "clamp" });
  return (
    <div style={{ position: "relative", width: width + 28, height: screenH + 28 }}>
      <div style={{ position: "absolute", inset: 0, borderRadius: 58, background: "#06070B", border: "3px solid rgba(255,255,255,0.35)", boxShadow: `0 30px 80px rgba(0,0,0,0.6), 0 0 60px ${C.violet}66` }} />
      <div style={{ position: "absolute", left: 14, top: 14, width, height: screenH, borderRadius: 44, overflow: "hidden" }}>
        <CanvasImage src={staticFile(src)} style={{ width, height: screenH }} />
        {children}
      </div>
      {/* volume buttons on the right edge */}
      <div style={{ position: "absolute", right: -9, top: 210, width: 12, height: 110, borderRadius: 6, background: press > 0.1 ? C.teal : "#3a3f55", translate: `${-press * 6}px 0px`, boxShadow: press > 0.1 ? `0 0 30px ${C.teal}` : "none" }} />
      <div style={{ position: "absolute", right: -9, top: 340, width: 12, height: 110, borderRadius: 6, background: "#3a3f55" }} />
      {pressAt !== undefined && (
        <div style={{ position: "absolute", left: width + 46, top: 228, opacity: hint, translate: `${interpolate(hint, [0, 1], [30, 0], { easing: Easing.out(Easing.cubic) })}px 0px`, display: "flex", alignItems: "center", gap: 10 }}>
          <div style={{ width: 0, height: 0, borderTop: "22px solid transparent", borderBottom: "22px solid transparent", borderRight: `30px solid ${C.teal}` }} />
          <div style={{ fontFamily: "JetBrains Mono", fontWeight: 800, fontSize: 40, color: C.teal, textShadow: "0 4px 0 #000" }}>VOL+</div>
        </div>
      )}
    </div>
  );
};
