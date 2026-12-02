import os, wave
from piper import PiperVoice
from piper.config import SynthesisConfig
v = PiperVoice.load("/tmp/claude-0/tts/es_ES-davefx-medium.onnx")
cfg = SynthesisConfig(length_scale=0.88, noise_scale=0.62, noise_w_scale=0.8)
V = {
 "hook": ["Esplit, con el botón de volumen.", "Haz un esplit, con el botón del volumen.", "¿Esplits con el botón de volumen?", "Haces split, con el botón de volumen.", "Con el botón de volumen, haces esplit."],
 "wr": ["Y el récord mundial, flotando encima, para copiarle la ruta.", "Y el vídeo del récord, flotando encima, para copiarle la ruta.", "Y el récord del mundo flotando encima, para copiarle la ruta.", "Y el mejor tiempo del mundo, flotando encima, para copiarle la ruta."],
 "deltas": ["En cada esplit sabes si vas por delante. Y tus mejores segmentos, brillan en oro.", "Cada split te dice si vas por delante. Y tus mejores segmentos, brillan en oro.", "Con cada esplit, sabes si vas por delante. Y tus mejores tramos, brillan en oro."],
 "free": ["Es gratis, sin anuncios, y con el código en Guíthab.", "Es gratis, no tiene anuncios, y el código está en Guit-hab.", "Totalmente gratis, sin anuncios, y con el código en Guitjab.", "Es gratis. Sin anuncios. Y el código, en GitHub."],
 "loop": ["Venga, pruébalo: pulsa el volumen.", "Pruébalo ya: pulsa el volumen.", "Ahora tú: pulsa el volumen."],
}
for k, lst in V.items():
    for i, t in enumerate(lst):
        p = f"scripts/variants/{k}_{i}"
        with wave.open(p + ".wav", "wb") as w: v.synthesize_wav(t, w, syn_config=cfg)
        open(p + ".txt", "w").write(t)
