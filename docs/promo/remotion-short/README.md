# Short vertical de Speedrun Mobile (Remotion)

`SpeedrunShort`: vídeo de 1080×1920 y 32,7 s para TikTok, YouTube Shorts y Reels.

**Guion** (`scripts/script.json`), hecho con la skill *viral-youtube-shorts*:
- **Gancho:** "Haz un split con el botón del volumen", con texto visible en el primer fotograma.
- **Subida de la apuesta:** el récord del mundo flotando encima del cronómetro.
- **Ritmo:** un cambio de plano cada 2–3 s.
- **Llamada a la acción:** "Enlace en el comentario fijado" (aún no hay vídeo largo al que enviar).
- **Final en bucle:** el último plano vuelve al primero, con "Ahora te toca: dale al volumen".

**Montaje** con las skills de Remotion:
- **Escenas:** una por componente (`src/scenes/`), en un `TransitionSeries` con overlays (destello más whoosh).
- **Mundo 3D low poly pixel:** `@remotion/three`, renderizado a 1/5 de resolución y ampliado con `image-rendering: pixelated`. Personajes originales (`src/three/`).
- **Subtítulos estilo TikTok:** `@remotion/captions`, con tiempos por palabra de whisper.cpp (`@remotion/install-whisper-cpp`) alineados al texto del guion.
- **Fuentes locales:** `@remotion/fonts`, con Space Grotesk y JetBrains Mono (OFL).
- **Narración:** Piper, voz `es_ES-davefx-medium` (dataset CC0). Whisper se usó también para comprobar que cada frase se entiende.
- **Audio:**
  - música chiptune y dos efectos sintetizados en `scripts/build.py`;
  - efectos CC0 de `@remotion/sfx`, detallados en `public/sfx/LICENSES.md`;
  - la música baja automáticamente cuando habla el narrador.

```bash
npm i
bash scripts/prepare.sh                 # capturas, icono y fuentes desde la app
pip install piper-tts==1.3.0 numpy      # + voz es_ES-davefx-medium (ver docs/promo/README.md)
python3 scripts/tts.py                  # public/vo/*.wav
node scripts/transcribe.mjs             # tiempos por palabra (descarga whisper.cpp y el modelo small)
python3 scripts/build.py                # src/data/timeline.json, public/captions.json, música y efectos
npx remotion studio                     # vista previa
npx remotion render SpeedrunShort out/speedrun-short.mp4 --crf=18
```

El render usa WebGL por software (`swangle`, en `remotion.config.ts`). Remotion es gratuito para
equipos de hasta 3 personas: ver https://www.remotion.dev/docs/license.
