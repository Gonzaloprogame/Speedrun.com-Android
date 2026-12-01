# Vídeo vertical (TikTok / Reels / Shorts)

`tiktok.mp4`: vídeo de 1080×1920 y ~44 s.
- **Mundo 3D low poly** con [three.js](https://threejs.org/), renderizado en Chromium a 216×384 y
  escalado ×5 sin suavizado para el efecto pixel.
- **Personajes originales hechos de bloques:** Runa la corredora, tres rivales y Modbot.
- **Pantallas reales de la app** (datos de demostración) dentro de un móvil.
- **Subtítulos estilo TikTok** con la palabra actual resaltada.
- **Narración** en español de España con Piper (`es_ES-davefx-medium`, CC0).
- **Música chiptune y efectos** sintetizados en `compose.py`.

Archivos:
- `script.py`: guion (texto en pantalla y texto hablado).
- `timeline.py`: duración y eventos de cada escena.
- `scene.js`: escenas 3D.
- `compose.py`: superposiciones, audio y codificación.

```bash
# Desde la raíz del repo: capturas de la app (incluye la secuencia del cronómetro)
./gradlew :app:testDebugUnitTest -PstoreAssets=true --tests '*Store*' --tests '*ScreenAudit*'

# En un directorio temporal (requiere Node, Python 3, ffmpeg y el Chromium de Playwright)
cp -r /ruta/al/repo/docs/promo/tiktok /tmp/tiktok && cd /tmp/tiktok
npm i three@0.170.0 playwright
pip install piper-tts==1.3.0 numpy pillow
B=https://huggingface.co/rhasspy/piper-voices/resolve/v1.0.0/es/es_ES/davefx/medium
curl -LO $B/es_ES-davefx-medium.onnx && curl -LO $B/es_ES-davefx-medium.onnx.json
PIPER_VOICE=es_ES-davefx-medium.onnx python3 tts.py   # vo_*.wav
python3 timeline.py                                    # timeline.json
node render3d.js frames3d                              # fotogramas 3D
REPO=/ruta/al/repo python3 compose.py                  # tiktok.mp4 + tiktok.srt
```
