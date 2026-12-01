# Speedrun Mobile

Aplicación Android nativa para la comunidad de speedrunning: consulta los datos públicos de
[speedrun.com](https://www.speedrun.com) a través de su API oficial y ofrece un toolkit propio
para practicar (cronómetro con splits, estadísticas, retos y carreras locales).

> Proyecto independiente. No está afiliado ni respaldado por speedrun.com. Los datos de la API se
> publican bajo **CC BY-NC 4.0**; imágenes y vídeos pertenecen a sus propietarios.

## Descargar

La app se distribuye como **APK firmado en [GitHub Releases](../../releases)** (Android 8.0 o
superior): descarga `SpeedrunMobile-<versión>.apk`, ábrelo y permite *Instalar apps desconocidas*
cuando Android lo pida. Las actualizaciones se instalan encima conservando tus datos. Cómo publicar
una versión: [docs/RELEASING.md](docs/RELEASING.md).

| Inicio | Inicio (claro) | Juegos | Ficha de juego |
|---|---|---|---|
| ![Home](docs/screenshots/home_dark.png) | ![Home claro](docs/screenshots/home_light.png) | ![Juegos](docs/screenshots/games_catalog.png) | ![Juego](docs/screenshots/game_detail.png) |

| Leaderboard con podio | Run | Timer con splits | Perfil |
|---|---|---|---|
| ![Leaderboard](docs/screenshots/leaderboard_podium.png) | ![Run](docs/screenshots/run_detail.png) | ![Timer](docs/screenshots/timer.png) | ![Perfil](docs/screenshots/profile.png) |

| Introducción: idioma | Introducción: inicio de sesión |
|---|---|
| ![Bienvenida](docs/screenshots/onboarding_welcome.png) | ![Login](docs/screenshots/onboarding_login.png) |

| Moderación: cola y asignación | Moderación: revisión | Moderación: revisadas por |
|---|---|---|
| ![Cola](docs/screenshots/moderation_queue.png) | ![Revisión](docs/screenshots/moderation_review.png) | ![Revisadas](docs/screenshots/moderation_reviewed.png) |

*Capturas generadas por los tests de UI (Compose + Robolectric) con datos de prueba ficticios; sin imágenes de red se muestran los placeholders con iniciales.*

## Funcionalidades

**Introducción en el primer arranque**: elección de idioma (sistema / español / inglés, aplicado al
instante), cómo funciona la app (datos oficiales vs. toolkit local) y cómo iniciar sesión con la
API Key de speedrun.com, con opción de vincularla ahí mismo o más tarde. Se puede volver a ver
desde *Ajustes → Acerca de*.

**Datos oficiales (API v1 de speedrun.com)**
- **Inicio**: buscador global (juegos + corredores), juegos activos ahora, juegos añadidos
  recientemente, récords destacados, runs verificadas recientemente, favoritos e historial.
- **Juegos**: catálogo paginado con búsqueda, filtros (plataforma, año, orden, series), ficha con
  metadatos, ruleset y métodos de timing, categorías (completo/niveles/misceláneas), niveles,
  variables, reglas, récords y enlaces a recursos.
- **Leaderboards**: clasificaciones completas, subcategorías, filtros por variables, plataforma,
  región, emulador, solo vídeo, método de timing y fecha; ordenación; comparación de dos corredores.
- **Runs**: corredores, tiempos por método, fecha, plataforma, región, emulador, verificación,
  verificador, vídeos, splits, comentario, variables y enlace a la run original.
- **Corredores**: búsqueda, perfil, PBs por juego, historial paginado, estadísticas y seguimiento.
- **Perfil**: vinculación real mediante **API Key** (validada con `GET /profile`), PBs propios,
  favoritos, seguidos, historial local y accesos al toolkit.
- **Notificaciones**: seguimiento en segundo plano (WorkManager) de récords mundiales, nuevos PBs,
  cambios de posición, nuevas runs y cambios de verificación; notificaciones oficiales con API Key.

**Moderación (para moderadores de juegos)**
- Cola de runs pendientes de los juegos que moderas (`GET /games?moderator=`), con filtro por
  categoría, días de espera y aviso de runs sin vídeo.
- Revisión completa (vídeos, tiempos, variables, comentario, reglas de la categoría y lista de
  comprobación) y acciones **Verificar** (con confirmación) o **Rechazar** (motivo obligatorio y
  motivos rápidos) mediante `PUT /runs/{id}/status` con tu API Key.
- Accesos desde *Perfil → Moderación* y desde la ficha de los juegos que moderas.
- **Asignación por moderador**: cada run pendiente muestra a qué moderador está asignada, con
  recuento por moderador y filtro "Mis asignadas". speedrun.com no asigna runs, así que es un
  **reparto sugerido** que la app calcula de forma determinista (*rendezvous hashing* sobre el id de
  la run y los moderadores del juego): todos los moderadores que usan la app ven el mismo reparto,
  sin servidor propio, y no cambia al verificarse otras runs.
- **Revisadas**: runs verificadas/rechazadas recientemente con quién las revisó (`examiner`, dato
  oficial), motivo de rechazo y resumen de revisiones por moderador.
- La API v1 asigna moderadores por juego: no expone el rol de verificador ni permisos por
  categoría; speedrun.com es quien autoriza cada cambio (403 si no tienes permiso).

**Speedrun Toolkit (local)**
- **Timer** de alta precisión basado en `SystemClock.elapsedRealtimeNanos()`: inicio, split,
  pausa/reanudación, undo, skip, reset, comparación contra PB o Best Segments, deltas, golds, suma
  de mejores, mejor tiempo posible, ritmo; autoguardado y recuperación tras muerte del proceso.
- **Splits**: múltiples conjuntos, editor de segmentos (crear, renombrar, reordenar, borrar,
  tiempos), importación/exportación **LiveSplit `.lss`**.
- **Multijugador**: 2–4 jugadores en un dispositivo, competitivo o cooperativo, resultados.
- **Estadísticas**: evolución del PB, consistencia y desviación por segmento, ahorro posible,
  comparación de intentos, historial, por juego/categoría; separadas de las estadísticas oficiales.
- **Competiciones**: retos con tiempo objetivo y plazo (automáticos si se vinculan a splits) e
  historial de carreras. Siempre marcados como resultados locales.

Español e inglés · tema oscuro (por defecto) y claro · móvil y tablet (barra flotante / rail,
contenido centrado con ancho máximo legible) · adaptada a pantallas pequeñas y fuente del sistema
hasta 200 % (textos que se ajustan en lugar de cortarse, timer compacto).

**Diseño propio**: tipografías Space Grotesk (títulos) y JetBrains Mono (tiempos), degradados
violeta→turquesa, cabeceras con la portada difuminada, podio para el top 3, tarjetas con borde
"glass" y animación al pulsar, skeletons con brillo, placeholders con iniciales y un timer cuyo
resplandor cambia según vayas por delante, por detrás o en récord.

## Requisitos y compilación

- JDK 17+ (probado con JDK 21), Android SDK con `platforms;android-36`.
- `local.properties` con `sdk.dir=...` (o variable `ANDROID_HOME`).

```bash
./gradlew :app:assembleDebug          # APK de depuración  -> app/build/outputs/apk/debug/
./gradlew :app:bundleRelease          # AAB de publicación -> app/build/outputs/bundle/release/
./gradlew test                        # tests unitarios, Room, Compose UI (Robolectric)
./gradlew :core:data:testDebugUnitTest -PliveApi=true   # integración con la API real
./gradlew lintDebug
./gradlew :app:testDebugUnitTest -PuiAudit=true --tests '*ScreenAudit*'  # auditoría visual
./gradlew :app:connectedDebugAndroidTest                # requiere dispositivo/emulador
```

### Firma de release

El APK/AAB de release se firma si existe `keystore.properties` (no versionado) en la raíz; si no,
se genera sin firmar. Las releases de GitHub se firman en CI con secretos del repositorio
(ver [docs/RELEASING.md](docs/RELEASING.md)):

```properties
storeFile=release.keystore
storePassword=...
keyAlias=...
keyPassword=...
```

## API Key de speedrun.com

speedrun.com **no ofrece OAuth**. Para vincular tu cuenta: *Ajustes → Cuenta → Obtener mi API Key*
(abre `https://www.speedrun.com/api/auth`), copia la clave y pégala en la app. Se valida con
`GET /profile`, se cifra con AES-GCM usando una clave del Android Keystore, se excluye de las
copias de seguridad y solo se envía (cabecera `X-API-Key`) en las peticiones que la requieren.
Se puede eliminar desde Ajustes; para invalidarla en el servidor hay que regenerarla en
speedrun.com. La app nunca pide contraseñas.

## Documentación

- [ARCHITECTURE.md](ARCHITECTURE.md) — módulos, capas, flujo de datos, decisiones.
- [API_DOCUMENTATION.md](API_DOCUMENTATION.md) — endpoints usados, caché, límites, errores.
- [ROADMAP.md](ROADMAP.md) — fases, estado verificado y limitaciones conocidas.
- [docs/RELEASING.md](docs/RELEASING.md) — firma y publicación de versiones en GitHub Releases.
- Política de privacidad: en la app (*Ajustes → Acerca de*) y en
  [docs/privacy-policy.html](docs/privacy-policy.html).
- [docs/play-store/](docs/play-store/) — ficha, formularios y gráficos por si se publica en Google
  Play en el futuro (las capturas usan datos de demostración ficticios; se generan con
  `./gradlew :app:testDebugUnitTest -PstoreAssets=true --tests '*Store*' --tests '*ScreenAudit*'`).

## Auditoría visual

`ScreenAuditTest` (opt-in con `-PuiAudit=true`) renderiza las 31 pantallas con datos de prueba en
5 configuraciones (oscuro/EN 411×891, ES 360×640 con fuente 130 %, tema claro, tablet horizontal
1280×800 y fuente 200 %) y guarda 113 capturas en `app/build/outputs/audit/<config>/`.

## Licencias y uso de datos

Datos de speedrun.com bajo [CC BY-NC 4.0](https://creativecommons.org/licenses/by-nc/4.0/):
uso no comercial y con atribución (visible en *Ajustes → Acerca de*). No se hace scraping, no se
redistribuyen imágenes (se cargan desde sus URLs originales) y los datos de leaderboards no se
usan para entrenar modelos de IA.

Tipografías Space Grotesk y JetBrains Mono bajo SIL Open Font License 1.1 (ver `licenses/`).
