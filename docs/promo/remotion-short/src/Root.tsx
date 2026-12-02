import { Composition, Folder } from "remotion";
import { ShortVideo } from "./ShortVideo";
import { CardScene } from "./scenes/CardScene";
import { CtaScene } from "./scenes/CtaScene";
import { DeltasScene } from "./scenes/DeltasScene";
import { FreeScene } from "./scenes/FreeScene";
import { HookScene } from "./scenes/HookScene";
import { MoreScene } from "./scenes/MoreScene";
import { WrScene } from "./scenes/WrScene";
import { scene, TIMELINE } from "./theme";

const W = TIMELINE.width, H = TIMELINE.height, FPS = TIMELINE.fps;
const LoopScene = () => <HookScene loop />;

export const RemotionRoot: React.FC = () => (
  <>
    <Folder name="Scenes">
      <Composition id="Hook" component={HookScene} width={W} height={H} fps={FPS} durationInFrames={scene("hook").durationInFrames} />
      <Composition id="Wr" component={WrScene} width={W} height={H} fps={FPS} durationInFrames={scene("wr").durationInFrames} />
      <Composition id="Deltas" component={DeltasScene} width={W} height={H} fps={FPS} durationInFrames={scene("deltas").durationInFrames} />
      <Composition id="Card" component={CardScene} width={W} height={H} fps={FPS} durationInFrames={scene("card").durationInFrames} />
      <Composition id="More" component={MoreScene} width={W} height={H} fps={FPS} durationInFrames={scene("more").durationInFrames} />
      <Composition id="Free" component={FreeScene} width={W} height={H} fps={FPS} durationInFrames={scene("free").durationInFrames} />
      <Composition id="Cta" component={CtaScene} width={W} height={H} fps={FPS} durationInFrames={scene("cta").durationInFrames} />
      <Composition id="Loop" component={LoopScene} width={W} height={H} fps={FPS} durationInFrames={scene("loop").durationInFrames} />
    </Folder>
    <Composition id="SpeedrunShort" component={ShortVideo} width={W} height={H} fps={FPS} durationInFrames={TIMELINE.durationInFrames} />
  </>
);
