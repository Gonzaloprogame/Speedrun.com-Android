import { Audio } from "@remotion/media";
import { AbsoluteFill, staticFile } from "remotion";
import { scene } from "../theme";

/** Scene voice-over, placed at the scene's lead-in. */
export const Voice: React.FC<{ id: string }> = ({ id }) => {
  const s = scene(id);
  return <Audio src={staticFile(`vo/${id}.wav`)} from={s.voFrom} name={`VO ${id}`} />;
};

export const Dim: React.FC<{ opacity?: number }> = ({ opacity = 0.35 }) => (
  <AbsoluteFill style={{ background: `rgba(8,6,20,${opacity})` }} />
);

export const Center: React.FC<{ top: number; children: React.ReactNode }> = ({ top, children }) => (
  <div style={{ position: "absolute", top, left: 0, right: 0, display: "flex", justifyContent: "center" }}>{children}</div>
);
