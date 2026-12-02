import { loadFont } from "@remotion/fonts";
import { staticFile } from "remotion";
import timeline from "./data/timeline.json";

export const TIMELINE = timeline;
export const FPS = timeline.fps;
export const C = {
  violet: "#7C5CFF", teal: "#2FE6C0", pink: "#FF5FA2", amber: "#FFC145", green: "#22C55E", red: "#FF4D6D",
  bg: "#0C0E14", text: "#FFFFFF",
};
export const SANS = "Space Grotesk";
export const MONO = "JetBrains Mono";

// Local fonts (SIL OFL 1.1, same files the app ships).
loadFont({ family: SANS, url: staticFile("fonts/space_grotesk.ttf"), weight: "300 700" });
loadFont({ family: MONO, url: staticFile("fonts/jetbrains_mono.ttf"), weight: "100 800" });

export const scene = (id: string) => {
  const s = TIMELINE.scenes.find((x) => x.id === id);
  if (!s) throw new Error(`Unknown scene ${id}`);
  return s;
};
