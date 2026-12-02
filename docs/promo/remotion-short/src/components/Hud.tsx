import { useCurrentFrame, useVideoConfig } from "remotion";
import { C, MONO, TIMELINE } from "../theme";

/** Speedrun-style HUD: the video's own running time and one segment per scene. */
export const Hud: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const cs = Math.floor((frame / fps) * 100);
  const time = `${Math.floor(cs / 6000)}:${String(Math.floor(cs / 100) % 60).padStart(2, "0")}.${String(cs % 100).padStart(2, "0")}`;
  const scenes = TIMELINE.scenes;
  return (
    <div style={{ position: "absolute", top: 205, left: "50%", translate: "-50% 0", width: 420, padding: "14px 26px 18px", borderRadius: 30, background: "rgba(10,8,24,0.78)", border: "2px solid rgba(255,255,255,0.18)" }}>
      <div style={{ fontFamily: MONO, fontWeight: 800, fontSize: 46, color: "white", textAlign: "center" }}>{time}</div>
      <div style={{ display: "flex", gap: 6, marginTop: 8 }}>
        {scenes.map((s) => {
          const done = frame >= s.from + s.durationInFrames;
          const cur = frame >= s.from && !done;
          return <div key={s.id} style={{ flex: 1, height: 10, borderRadius: 5, background: done ? (s.id === "deltas" ? C.amber : C.teal) : cur ? C.violet : "#464664" }} />;
        })}
      </div>
    </div>
  );
};
