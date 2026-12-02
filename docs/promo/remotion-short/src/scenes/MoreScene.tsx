import { Audio } from "@remotion/media";
import { AbsoluteFill, Sequence, useCurrentFrame, staticFile } from "remotion";
import { Phone } from "../components/Phone";
import { Headline } from "../components/Text";
import { C, scene } from "../theme";
import { Center, Voice } from "./common";

/** Fast tour: rankings, run videos inside the app, local races. Cuts follow the voice. */
export const MoreScene: React.FC = () => {
  const s = scene("more");
  const frame = useCurrentFrame();
  const shots = [
    { at: 0, src: "screens/leaderboard.png", label: "CLASIFICACIONES", color: C.violet },
    { at: (s.wordFrames.videos ?? 85) - 4, src: "screens/review.png", label: "VÍDEOS EN LA APP", color: C.pink },
    { at: (s.wordFrames.carreras ?? 139) - 4, src: "screens/race.png", label: "CARRERAS DE 2 A 4", color: C.amber },
  ];
  const cur = shots.filter((x) => frame >= x.at).length - 1;
  return (
    <AbsoluteFill style={{ background: "linear-gradient(160deg,#0C0E14,#1A1240 55%,#0B2A2B)" }}>
      <Sequence from={shots[cur].at} layout="none" name={shots[cur].label}>
        <Headline text={shots[cur].label} color={shots[cur].color} />
      </Sequence>
      <Center top={560}><Phone src={shots[cur].src} width={400} /></Center>
      {shots.slice(1).map((x) => (
        <Sequence key={x.at} from={x.at} durationInFrames={20} layout="none"><Audio src={staticFile("sfx/switch.wav")} volume={0.7} /></Sequence>
      ))}
      <Voice id="more" />
    </AbsoluteFill>
  );
};
