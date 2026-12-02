import { Audio } from "@remotion/media";
import { TransitionSeries } from "@remotion/transitions";
import { Fragment } from "react";
import { AbsoluteFill, interpolate, staticFile, useCurrentFrame, useVideoConfig } from "remotion";
import { Captions } from "./components/Captions";
import { Hud } from "./components/Hud";
import { CardScene } from "./scenes/CardScene";
import { CtaScene } from "./scenes/CtaScene";
import { DeltasScene } from "./scenes/DeltasScene";
import { FreeScene } from "./scenes/FreeScene";
import { HookScene } from "./scenes/HookScene";
import { MoreScene } from "./scenes/MoreScene";
import { WrScene } from "./scenes/WrScene";
import { TIMELINE } from "./theme";

const SCENES: Record<string, React.FC> = {
  hook: () => <HookScene />, wr: WrScene, deltas: DeltasScene, card: CardScene,
  more: MoreScene, free: FreeScene, cta: CtaScene, loop: () => <HookScene loop />,
};

/** Cut accent: a short white flash with a CC0 whoosh. Overlays do not change the timeline length. */
const Flash: React.FC = () => {
  const frame = useCurrentFrame();
  const { durationInFrames } = useVideoConfig();
  return (
    <AbsoluteFill style={{ background: "white", opacity: interpolate(frame, [0, durationInFrames / 2, durationInFrames], [0, 0.55, 0]) }}>
      <Audio src={staticFile("sfx/whoosh.wav")} volume={0.5} />
    </AbsoluteFill>
  );
};

/** Music ducks under the narrator (voice intervals come from the timeline). */
const voiceRanges = TIMELINE.scenes.map((s) => [s.from + s.voFrom, s.from + s.voFrom + s.voDurationInFrames]);
const musicVolume = (f: number) => {
  const talking = voiceRanges.some(([a, b]) => f >= a - 3 && f <= b + 3);
  const fadeOut = interpolate(f, [TIMELINE.durationInFrames - 20, TIMELINE.durationInFrames], [1, 0.4], { extrapolateLeft: "clamp", extrapolateRight: "clamp" });
  return (talking ? 0.11 : 0.3) * fadeOut;
};

export const ShortVideo: React.FC = () => (
  <AbsoluteFill style={{ backgroundColor: "#0C0E14" }}>
    <TransitionSeries>
      {TIMELINE.scenes.map((s, i) => {
        const Scene = SCENES[s.id];
        return (
          <Fragment key={s.id}>
            {i > 0 && (
              <TransitionSeries.Overlay durationInFrames={8}>
                <Flash />
              </TransitionSeries.Overlay>
            )}
            <TransitionSeries.Sequence name={s.id} durationInFrames={s.durationInFrames}>
              <Scene />
            </TransitionSeries.Sequence>
          </Fragment>
        );
      })}
    </TransitionSeries>
    <Audio src={staticFile("audio/music.wav")} volume={musicVolume} name="Music (original)" />
    <Hud />
    <Captions />
  </AbsoluteFill>
);
