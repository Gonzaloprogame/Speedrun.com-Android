import { AbsoluteFill, Easing, interpolate, useCurrentFrame } from "remotion";
import { Phone } from "../components/Phone";
import { Headline } from "../components/Text";
import { PixelWorld } from "../three/PixelWorld";
import { C, SANS, scene } from "../theme";
import { Center, Voice } from "./common";

/** The reference run floating over the timer (in the app: "Practicar con este vídeo"). */
export const WrScene: React.FC = () => {
  const s = scene("wr");
  const frame = useCurrentFrame();
  const enter = interpolate(frame, [4, 22], [1, 0], { extrapolateLeft: "clamp", extrapolateRight: "clamp", easing: Easing.out(Easing.back(1.4)) });
  const W = 300, H = Math.round((W * 9) / 16);
  return (
    <AbsoluteFill style={{ background: "linear-gradient(160deg,#0C0E14,#1A1240 55%,#0B2A2B)" }}>
      <Headline text={s.headline} color={C.amber} />
      <Center top={560}>
        <Phone src="screens/timer_seq_3.png" width={400}>
          {/* Floating mini player, like the app's: drag bar above the video, nothing over it. */}
          <div style={{ position: "absolute", top: 112, right: 10, width: W, borderRadius: 16, overflow: "hidden", border: `2px solid ${C.violet}`, boxShadow: "0 18px 40px rgba(0,0,0,0.6)",
            translate: `${enter * 420}px ${Math.sin(frame / 9) * 4}px` }}>
            <div style={{ height: 30, background: "#1A1240", color: "white", fontFamily: SANS, fontSize: 15, fontWeight: 600, display: "flex", alignItems: "center", paddingLeft: 10, gap: 8 }}>
              <span style={{ letterSpacing: 2, opacity: 0.7 }}>⠿</span> Vídeo de referencia
            </div>
            <div style={{ position: "relative", width: W, height: H }}>
              <PixelWorld variant="run" width={W} height={H} timeOffset={2} />
              <div style={{ position: "absolute", left: 8, bottom: 6, fontFamily: "JetBrains Mono", fontWeight: 800, fontSize: 16, color: C.amber, textShadow: "0 2px 0 #000" }}>WR 6:41.00</div>
            </div>
          </div>
        </Phone>
      </Center>
      <Voice id="wr" />
    </AbsoluteFill>
  );
};
