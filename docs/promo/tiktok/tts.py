import os, sys, wave
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from piper import PiperVoice
from piper.config import SynthesisConfig
from script import SCENES
v = PiperVoice.load(os.environ.get("PIPER_VOICE", "/tmp/claude-0/tts/es_ES-davefx-medium.onnx"))
cfg = SynthesisConfig(length_scale=0.9, noise_scale=0.62, noise_w_scale=0.8)
for sid, _, spoken in SCENES:
    with wave.open(f"vo_{sid}.wav", "wb") as w:
        v.synthesize_wav(spoken, w, syn_config=cfg)
