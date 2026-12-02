"""Spanish (Spain) voice-over with Piper (es_ES-davefx-medium, CC0 dataset) → public/vo/<id>.wav"""
import json, os, sys, wave
from piper import PiperVoice
from piper.config import SynthesisConfig
here = os.path.dirname(os.path.abspath(__file__))
script = json.load(open(os.path.join(here, "script.json"), encoding="utf-8"))
voice = PiperVoice.load(os.environ.get("PIPER_VOICE", "/tmp/claude-0/tts/es_ES-davefx-medium.onnx"))
cfg = SynthesisConfig(length_scale=0.88, noise_scale=0.62, noise_w_scale=0.8)
out = os.path.join(here, "..", "public", "vo")
os.makedirs(out, exist_ok=True)
for line in script["lines"]:
    with wave.open(os.path.join(out, f"{line['id']}.wav"), "wb") as w:
        voice.synthesize_wav(line["spoken"], w, syn_config=cfg)
print("ok")
