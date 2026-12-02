// Transcribes each voice-over clip with whisper.cpp (Remotion's @remotion/install-whisper-cpp)
// → scripts/whisper/<id>.json (raw tokens with timestamps). Also used to check pronunciation.
import path from "path";
import fs from "fs";
import { execSync } from "child_process";
import { downloadWhisperModel, installWhisperCpp, transcribe, toCaptions } from "@remotion/install-whisper-cpp";

const root = path.resolve(path.dirname(new URL(import.meta.url).pathname), "..");
const to = path.join(root, "whisper.cpp");
const model = "small";
await installWhisperCpp({ to, version: "1.5.5" });
await downloadWhisperModel({ model, folder: to });
const script = JSON.parse(fs.readFileSync(path.join(root, "scripts/script.json"), "utf8"));
fs.mkdirSync(path.join(root, "scripts/whisper"), { recursive: true });
for (const line of script.lines) {
  const wav16 = path.join(root, "scripts/whisper", `${line.id}.16k.wav`);
  execSync(`ffmpeg -y -loglevel error -i ${path.join(root, "public/vo", line.id + ".wav")} -ar 16000 -ac 1 ${wav16}`);
  const out = await transcribe({ model, whisperPath: to, whisperCppVersion: "1.5.5", inputPath: wav16, tokenLevelTimestamps: true, language: "es" });
  const { captions } = toCaptions({ whisperCppOutput: out });
  fs.writeFileSync(path.join(root, "scripts/whisper", `${line.id}.json`), JSON.stringify(captions, null, 1));
  console.log(line.id.padEnd(7), "|", captions.map((c) => c.text).join("").trim());
}
