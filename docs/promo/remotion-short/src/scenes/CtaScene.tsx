import { AbsoluteFill, CanvasImage, Easing, interpolate, staticFile, useCurrentFrame } from "remotion";
import { Headline } from "../components/Text";
import { PixelWorld } from "../three/PixelWorld";
import { C, MONO, SANS, scene } from "../theme";
import { Dim, Voice } from "./common";

/** No long-form exists yet, so the CTA points to the pinned comment with the download link. */
export const CtaScene: React.FC = () => {
  const s = scene("cta");
  const frame = useCurrentFrame();
  const pop = (d: number) => interpolate(frame, [d, d + 8], [0.6, 1], { extrapolateLeft: "clamp", extrapolateRight: "clamp", easing: Easing.out(Easing.back(2)) });
  // Show the call to action as the narrator says "enlace".
  const fijado = (s.wordFrames.enlace ?? 60) + 14;
  return (
    <AbsoluteFill>
      <PixelWorld variant="crew" width={1080} height={1920} timeOffset={3} />
      <Dim opacity={0.55} />
      <div style={{ position: "absolute", top: 400, left: 0, right: 0, display: "flex", flexDirection: "column", alignItems: "center", gap: 20 }}>
        <CanvasImage src={staticFile("icon.png")} style={{ width: 170, height: 170, borderRadius: 40, scale: `${pop(2)}` }} />
        <div style={{ fontFamily: SANS, fontWeight: 700, fontSize: 104, color: "white", WebkitTextStroke: "14px #000", paintOrder: "stroke fill", scale: `${pop(6)}` }}>
          Speedrun <span style={{ color: C.teal }}>Mobile</span>
        </div>
        <div style={{ fontFamily: SANS, fontWeight: 600, fontSize: 46, color: "#d8d2ff" }}>App para Android · gratis</div>
      </div>
      <Headline text={"📌 " + s.headline} color={C.amber} size={70} top={880} delay={fijado - 18} />
      <div style={{ position: "absolute", top: 1068, left: 0, right: 0, textAlign: "center", fontFamily: MONO, fontWeight: 700, fontSize: 30, color: C.teal, opacity: interpolate(frame, [fijado - 10, fijado], [0, 1], { extrapolateLeft: "clamp", extrapolateRight: "clamp" }) }}>
        github.com/Gonzaloprogame/Speedrun.com-Android
      </div>
      <div style={{ position: "absolute", top: 1125, left: 90, right: 90, textAlign: "center", fontFamily: SANS, fontSize: 26, color: "rgba(235,235,245,0.85)" }}>
        App independiente, no afiliada a speedrun.com · Datos de speedrun.com bajo CC BY-NC 4.0
      </div>
      <Voice id="cta" />
    </AbsoluteFill>
  );
};
