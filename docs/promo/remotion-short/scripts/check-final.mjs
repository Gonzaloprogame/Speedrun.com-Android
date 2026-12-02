import path from "path"; import { transcribe, toCaptions } from "@remotion/install-whisper-cpp";
const out = await transcribe({ model: "small", whisperPath: path.resolve("whisper.cpp"), whisperCppVersion: "1.5.5", inputPath: path.resolve("out/final16k.wav"), tokenLevelTimestamps: true, language: "es" });
const { captions } = toCaptions({ whisperCppOutput: out });
let line = "", t0 = 0;
for (const c of captions) { if (c.text.startsWith(" ") && line.length > 60) { console.log(`[${(t0/1000).toFixed(1)}s] ${line.trim()}`); line = ""; t0 = c.startMs; } line += c.text; }
console.log(`[${(t0/1000).toFixed(1)}s] ${line.trim()}`);
