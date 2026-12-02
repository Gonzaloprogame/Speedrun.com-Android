import { Audio } from "@remotion/media";
import { AbsoluteFill, Sequence, staticFile, useCurrentFrame } from "remotion";
import { Phone } from "../components/Phone";
import { Headline, Pop } from "../components/Text";
import { PixelWorld } from "../three/PixelWorld";
import { C, scene } from "../theme";
import { Center, Dim, Voice } from "./common";

/**
 * Frame 1 is the hook (no logo, no intro): the phone, the timer running and the volume key.
 * [loop]: the closing scene reuses this layout so the Short loops back into its first frame.
 */
export const HookScene: React.FC<{ loop?: boolean }> = ({ loop = false }) => {
  const id = loop ? "loop" : "hook";
  const s = scene(id);
  const frame = useCurrentFrame();
  // Press right after "volumen" is said, so the click never masks the word.
  const pressAt = (s.wordFrames.volumen ?? 30) + 10;
  const before = loop ? "screens/timer_seq_0.png" : "screens/timer_seq_1.png";
  const after = loop ? "screens/timer_seq_1.png" : "screens/timer_seq_2.png";
  return (
    <AbsoluteFill>
      <PixelWorld variant="run" width={1080} height={1920} timeOffset={loop ? 6 : 0} />
      <Dim opacity={0.3} />
      {/* Visible on frame 1: the hook must read on mute before anything moves. */}
      <Headline text={s.headline} delay={-8} />
      <Center top={560}>
        <Phone src={frame < pressAt ? before : after} pressAt={pressAt} width={400} />
      </Center>
      {!loop && <Pop text="-1.0" at={pressAt + 1} x={540} y={690} />}
      {loop && <Pop text="¡GO!" at={pressAt + 1} x={540} y={690} color={C.teal} />}
      <Sequence from={pressAt - 2} durationInFrames={20} layout="none"><Audio src={staticFile("sfx/mouse-click.wav")} volume={0.6} /></Sequence>
      <Sequence from={pressAt} durationInFrames={10} layout="none"><Audio src={staticFile("audio/blip.wav")} volume={0.6} /></Sequence>
      <Voice id={id} />
    </AbsoluteFill>
  );
};
