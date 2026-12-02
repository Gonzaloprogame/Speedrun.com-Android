import { Audio } from "@remotion/media";
import { AbsoluteFill, Sequence, staticFile, useCurrentFrame } from "remotion";
import { Phone } from "../components/Phone";
import { Headline, Pop } from "../components/Text";
import { C, scene } from "../theme";
import { Center, Voice } from "./common";

/** The run advances split by split: green deltas, then the gold segments ("¡ORO!"). */
export const DeltasScene: React.FC = () => {
  const s = scene("deltas");
  const frame = useCurrentFrame();
  const oro = s.wordFrames.oro ?? 120;
  // Cut every ~0.9 s (a shot reset every 2–3 s keeps eyes on screen).
  const cuts = [0, 28, 56, 84, oro - 6];
  const deltas = ["", "-3.0", "-4.0", "-6.0", ""];
  const idx = cuts.filter((c) => frame >= c).length - 1;
  const screen = `screens/timer_seq_${[2, 3, 4, 5, 6][idx]}.png`;
  return (
    <AbsoluteFill style={{ background: "linear-gradient(160deg,#0C0E14,#14203a 55%,#0B2A2B)" }}>
      <Headline text={frame < oro - 6 ? s.headline : "¡ORO! = TU MEJOR TRAMO"} color={frame < oro - 6 ? C.green : C.amber} delay={frame < oro - 6 ? 0 : oro - 6} />
      <Center top={560}><Phone src={screen} width={400} /></Center>
      {cuts.slice(1, 4).map((c, i) => (
        <Sequence key={c} from={c} durationInFrames={40} layout="none">
          <Pop text={deltas[i + 1]} at={0} x={540} y={700} />
          <Audio src={staticFile("audio/blip.wav")} volume={0.55} />
        </Sequence>
      ))}
      <Pop text="¡ORO!" at={oro} x={540} y={760} color={C.amber} size={150} hold={34} />
      <Sequence from={oro} durationInFrames={30} layout="none"><Audio src={staticFile("audio/gold.wav")} volume={0.7} /></Sequence>
      <Voice id="deltas" />
    </AbsoluteFill>
  );
};
