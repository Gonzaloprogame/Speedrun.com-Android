# Publicar Speedrun Mobile en Google Play (opcional, futuro)

> La distribución actual es por **GitHub Releases** ([../RELEASING.md](../RELEASING.md)). Esta guía
> queda preparada por si más adelante se abre una cuenta de desarrollador de Google Play (pago único
> de 25 USD). La clave de firma actual sirve como clave de subida con Play App Signing.

Todo lo necesario para la primera publicación, en el orden en que lo pide Play Console.
Los textos de la ficha están en [`listing-es.md`](listing-es.md) y [`listing-en.md`](listing-en.md),
los gráficos en [`graphics/`](graphics/) y la política de privacidad en
[`../privacy-policy.html`](../privacy-policy.html) (generada con `python3 docs/tools/privacy_html.py`
a partir del texto que incluye la app en *Ajustes → Acerca de → Política de privacidad*).

## 0. Antes de empezar

1. **Cuenta de desarrollador** en <https://play.google.com/console> (pago único de 25 USD y
   verificación de identidad). Las cuentas **personales** nuevas deben hacer una **prueba cerrada
   con al menos 12 testers durante 14 días seguidos** antes de poder pedir acceso a producción.
2. **Correo de contacto** público del desarrollador (lo pide la ficha; la política de privacidad
   remite a él).
3. **Alojar la política de privacidad** en una URL pública (el repositorio es privado, así que
   GitHub Pages no sirve sin plan de pago). Opciones gratuitas: un repositorio público solo con
   `privacy-policy.html` + GitHub Pages, Google Sites o Netlify Drop (arrastrar el archivo).

## 1. Firma

- `bundleRelease` firma automáticamente si existe `keystore.properties` en la raíz (no versionado).
- La clave de subida (`upload-keystore.jks`, alias `upload`) se entrega aparte y **no está en git**.
  Guarda el `.jks` y sus contraseñas en dos sitios seguros (gestor de contraseñas + copia offline).
- Usa **Play App Signing** (opción por defecto al crear la app): Google guarda la clave de firma
  definitiva y tú solo subes con la clave de subida. Si pierdes la de subida, puedes pedir a Google
  que la restablezca; sin Play App Signing, perderla impediría actualizar la app.
- CI: el workflow firma el AAB si existen los secretos del repositorio `UPLOAD_KEYSTORE_BASE64`,
  `UPLOAD_KEYSTORE_PASSWORD`, `UPLOAD_KEY_ALIAS` y `UPLOAD_KEY_PASSWORD`
  (*Settings → Secrets and variables → Actions*). `UPLOAD_KEYSTORE_BASE64` es el `.jks` en base64.

## 2. Crear la app

- Nombre: **Speedrun Mobile** · Idioma predeterminado: Español (España) · Tipo: **Aplicación** ·
  **Gratuita** (no se podrá cambiar a de pago; además los datos CC BY-NC exigen uso no comercial).
- Declaraciones: cumple las políticas para desarrolladores y las leyes de exportación de EE. UU.

## 3. Contenido de la app (Política → Contenido de la app)

| Formulario | Respuesta |
|---|---|
| Política de privacidad | URL pública de `privacy-policy.html` |
| Anuncios | **No**, la app no contiene anuncios |
| Acceso a la app | **Todas las funciones están disponibles sin restricciones**. La vinculación con API Key es opcional; si revisión pide acceso, indica que no es necesario para probar la app (la moderación solo aparece a moderadores reales de speedrun.com). |
| Clasificación de contenido | Ver sección 4 |
| Público objetivo | **13 años o más** (13–15, 16–17, 18+). No dirigida a niños; responde que la app **no** atrae especialmente a niños |
| Apps de noticias | No |
| Apps de salud | No |
| Apps financieras | No |
| Apps gubernamentales | No |
| ID de publicidad | **No** usa el ID de publicidad |
| Seguridad de los datos | Ver sección 5 |

## 4. Clasificación de contenido (cuestionario IARC)

- Categoría: **Todas las demás tipos de apps** (no es un juego; es una utilidad/referencia).
- Violencia, sexo, lenguaje, drogas, apuestas: **No**.
- ¿Los usuarios pueden interactuar o intercambiar contenido entre sí? **No** (la app solo lee
  datos públicos; no hay chat ni publicación de contenido).
- ¿Comparte la ubicación del usuario con otros? **No**.
- ¿Permite compras digitales? **No**.
- ¿Contiene contenido generado por usuarios? La app **muestra** nombres de usuario y comentarios
  de runs de speedrun.com, pero no permite publicarlos. Si el cuestionario lo pregunta, indícalo así.
- Resultado esperado: PEGI 3 / Everyone.

## 5. Seguridad de los datos

Base: la app no tiene servidor propio, ni analítica, ni anuncios, ni SDKs de terceros que
recojan datos (dependencias: AndroidX, Retrofit/OkHttp, kotlinx.serialization, Coil, Hilt, Room).

Respuesta recomendada (conservadora):

1. **¿Tu app recoge o comparte alguno de los tipos de datos de usuario requeridos?** → **Sí**,
   por la API Key opcional, que sale del dispositivo hacia speedrun.com.
2. **¿Todos los datos recogidos se cifran en tránsito?** → **Sí** (solo HTTPS).
3. **¿Ofreces a los usuarios una forma de solicitar que se eliminen sus datos?** → **Sí**: la API
   Key se borra desde Ajustes y todos los datos locales al borrar los datos de la app; el
   desarrollador no conserva nada.
4. Tipos de datos:
   - **Información personal → ID de usuario** (API Key / identificador de la cuenta de
     speedrun.com): **Recogido** · **No compartido** (se envía solo al servicio que el usuario
     elige vincular) · **Opcional** · Finalidad: **Funcionalidad de la app** y **Gestión de la
     cuenta** · No se procesa de forma efímera (se guarda cifrada en el dispositivo).
   - Ningún otro tipo: no hay ubicación, contactos, fotos, archivos (los `.lss` se leen/escriben
     solo donde el usuario elige y no salen del dispositivo), información financiera, de salud,
     mensajes, audio, identificadores de dispositivo ni diagnósticos.
   - Las búsquedas y consultas a la API pública se envían a speedrun.com para mostrar datos y no
     se guardan fuera del dispositivo. Si prefieres declararlo también: **Actividad en la app →
     Historial de búsqueda en la app**: Recogido · No compartido · Obligatorio · Funcionalidad de
     la app · Procesado de forma efímera.

> La responsabilidad legal de este formulario es del desarrollador; estas respuestas reflejan el
> comportamiento del código en esta versión.

## 6. Ficha de Play Store

- Categoría: **Herramientas** (alternativa: Entretenimiento) · Etiquetas: speedrun, cronómetro.
- Textos: `listing-es.md` (idioma principal) y traducción en-US con `listing-en.md`.
- Gráficos (`graphics/`):
  - Icono 512×512: `icon-512.png`
  - Gráfico de funciones 1024×500: `feature-graphic-es.png` / `feature-graphic-en.png`
  - Capturas de teléfono 1080×2160 (`phone-es-*.png` y `phone-en-*.png`): mínimo 2, máximo 8 por
    idioma.
  - Capturas de tablet 1920×1200 (`tablet-*.png`): opcionales, recomendadas.
- Las capturas usan datos de demostración genéricos (juego y corredores ficticios) para no atribuir
  tiempos inventados a personas reales ni usar marcas de juegos de terceros. Puedes sustituirlas
  por capturas reales de tu móvil con datos de speedrun.com.

## 7. Prueba y lanzamiento

1. **Pruebas internas**: sube el AAB firmado (`./gradlew :app:bundleRelease`), añade tu correo como tester e
   instálala desde el enlace de Play. Recorre la [lista de comprobación](#8-lista-de-comprobación-en-dispositivo).
2. **Prueba cerrada** (obligatoria para cuentas personales nuevas): 12+ testers, 14 días.
3. **Producción**: países, revisión (de horas a varios días) y publicación.

Para cada actualización sube `versionCode` en `app/build.gradle.kts` (1 → 2 → 3…) y
`versionName` (1.0.0 → 1.0.1…).

## 8. Lista de comprobación en dispositivo

Con el APK de release firmado (`SpeedrunMobile-1.0.0.apk` de GitHub Releases), que es la build
optimizada con R8, la misma que recibirán los usuarios:

- [ ] Primer arranque: introducción, elegir idioma (cambia al instante), saltar o completar.
- [ ] Inicio carga juegos activos, récords y runs recientes (comprueba que no hay pantallas vacías:
      sería un problema de R8/serialización).
- [ ] Buscar un juego → ficha → categoría → leaderboard con filtros → run → corredor.
- [ ] Vincular API Key en Ajustes; ver Perfil con tus PBs; notificaciones oficiales.
- [ ] Timer: iniciar, split, pausar, deshacer, terminar; bloquear la pantalla y volver; cerrar la
      app desde recientes y reabrir (debe recuperar el tiempo).
- [ ] Splits: importar y exportar un `.lss` (selector de archivos del sistema).
- [ ] Seguir un juego y activar comprobaciones: aceptar el permiso de notificaciones.
- [ ] Modo avión: los datos ya vistos se muestran con aviso de "sin conexión".
- [ ] Tema claro, idioma inglés y fuente grande del sistema.
- [ ] Ajustes → Acerca de → Política de privacidad se abre.
