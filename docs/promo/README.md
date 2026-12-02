# Vídeo promocional

`render.py` genera `promo.mp4` (1920×1080, 30 fps, ~85 s) y `promo.srt`.
- **Imágenes:** pantallas reales de la app con datos de demostración ficticios.
- **Narración:** en español de España con [Piper](https://github.com/rhasspy/piper), usando la voz
  `es_ES-davefx-medium` (dataset CC0), en local.
- **Música:** sintetizada en el propio script, sin audio de terceros.
- **Guion:** en `script.py`, con el texto en pantalla y el texto hablado; este último escribe los
  anglicismos como se pronuncian.

```bash
# 1. Capturas (desde la raíz del repo)
./gradlew :app:testDebugUnitTest -PstoreAssets=true --tests '*Store*' --tests '*ScreenAudit*'

# 2. Voz y vídeo (en un directorio temporal)
pip install piper-tts==1.3.0 numpy pillow        # y ffmpeg instalado
B=https://huggingface.co/rhasspy/piper-voices/resolve/v1.0.0/es/es_ES/davefx/medium
curl -LO $B/es_ES-davefx-medium.onnx && curl -LO $B/es_ES-davefx-medium.onnx.json
python3 /ruta/al/repo/docs/promo/tts.py          # vo_*.wav
python3 /ruta/al/repo/docs/promo/render.py preview   # una imagen por escena
python3 /ruta/al/repo/docs/promo/render.py           # promo.mp4 + promo.srt
```
