import { AbsoluteFill } from "remotion";
import { Headline } from "../components/Text";
import { PixelWorld } from "../three/PixelWorld";
import { C, scene } from "../theme";
import { Voice } from "./common";

export const FreeScene: React.FC = () => {
  const s = scene("free");
  return (
    <AbsoluteFill>
      <PixelWorld variant="crew" width={1080} height={1920} />
      <Headline text={s.headline} color={C.amber} size={104} top={420} />
      <Voice id="free" />
    </AbsoluteFill>
  );
};
