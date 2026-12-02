import fs from "fs"; import path from "path"; import { execSync } from "child_process";
import { transcribe, toCaptions } from "@remotion/install-whisper-cpp";
const dir = "scripts/variants"; const to = path.resolve("whisper.cpp");
for (const f of fs.readdirSync(dir).filter((f) => f.endsWith(".wav") && !f.includes("16k")).sort()) {
  const w16 = path.join(dir, f.replace(".wav", ".16k.wav"));
  execSync(`ffmpeg -y -loglevel error -i ${path.join(dir, f)} -ar 16000 -ac 1 ${w16}`);
  const out = await transcribe({ model: "small", whisperPath: to, whisperCppVersion: "1.5.5", inputPath: path.resolve(w16), tokenLevelTimestamps: true, language: "es" });
  const heard = toCaptions({ whisperCppOutput: out }).captions.map((c) => c.text).join("").trim();
  console.log(f.replace(".wav", "").padEnd(9), "|", fs.readFileSync(path.join(dir, f.replace(".wav", ".txt")), "utf8"), "\n          →", heard);
}
