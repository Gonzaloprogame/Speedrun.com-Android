# Integración con la API de speedrun.com

- Documentación oficial: <https://github.com/speedruncomorg/api/tree/master/version1>
- Base: `https://www.speedrun.com/api/v1/` (REST, JSON, solo lectura salvo operaciones autenticadas).
- Licencia de los datos: CC BY-NC 4.0.

Todos los endpoints y modelos se verificaron contra la documentación **y** contra respuestas reales
(noviembre de 2026). Varias respuestas reales están en `core/network/src/test/resources/fixtures`.

## Endpoints usados

| Endpoint | Uso en la app | Parámetros / embeds |
|---|---|---|
| `GET /games` | Catálogo, búsqueda, juegos nuevos | `name`, `platform`, `region`, `released`, `orderby` (`name.int`, `released`, `created`, `similarity`), `direction`, `max`, `offset` |
| `GET /games/{id}` | Ficha de juego | `embed=categories,levels,variables,platforms,regions` |
| `GET /games/{id}/records` | Récords destacados / pestaña Récords | `top=1`, `scope=full-game`, `miscellaneous=no`, `skip-empty=yes`, `embed=category,players` |
| `GET /categories/{id}` | Categoría suelta | — |
| `GET /categories/{id}/variables` | Variables aplicables, etiquetas de valores | — |
| `GET /categories/{id}/records` | Top 3 de la categoría (por nivel en IL) | `top=3`, `skip-empty=yes`, `embed=level,players` |
| `GET /leaderboards/{game}/category/{cat}` | Leaderboard de juego completo | `top`, `platform`, `region`, `emulators`, `video-only`, `timing`, `date`, `var-{id}`, `embed=players,platforms,regions,variables` |
| `GET /leaderboards/{game}/level/{lvl}/{cat}` | Leaderboard de nivel | igual que el anterior |
| `GET /runs` | Actividad reciente, historial del corredor, seguimiento de juegos | `status`, `game`, `category`, `level`, `user`, `orderby` (`submitted`, `verify-date`, `date`), `direction`, `embed=game,category,level,players` |
| `GET /runs/{id}` | Detalle de run | `embed=game,category,level,players,platform,region` |
| `GET /users` | Búsqueda de corredores | `name` |
| `GET /users/{id}` | Perfil, verificador | — |
| `GET /users/{id}/personal-bests` | PBs, estadísticas, seguimiento | `embed=game,category,level` |
| `GET /platforms`, `GET /regions` | Filtros | `max=200`, paginado |
| `GET /series`, `/series/{id}`, `/series/{id}/games` | Filtro por serie | `name` |
| `GET /profile` 🔒 | Validación de API Key y perfil propio | cabecera `X-API-Key` |
| `GET /notifications` 🔒 | Notificaciones oficiales | `orderby=created`, `direction=desc` |

| `GET /games?moderator={userId}` | Juegos que modera el usuario vinculado (rol desde `moderators`) | `max=200` |
| `GET /runs?game={id}&status=new` | Cola de moderación | `orderby=submitted`, `direction=asc`, embeds |
| `GET /games/{id}?embed=moderators` | Equipo de moderación (usuarios completos; los roles salen de la lectura sin embed) | — |
| `GET /runs?game={id}&status=verified\|rejected` | Pestaña "Revisadas": quién revisó cada run (`status.examiner`) | `orderby=verify-date` / `submitted`, `direction=desc` |
| `PUT /runs/{id}/status` 🔒 | Verificar o rechazar una run (solo moderadores) | Cuerpo `{"status":{"status":"verified"}}` o `{"status":{"status":"rejected","reason":"…"}}` |

🔒 = requiere API Key. No se usan `POST /runs`, `PUT /runs/{id}/players` ni `DELETE /runs/{id}`.

**Moderación**: `PUT /runs/{id}/status` nunca se reintenta automáticamente (acción deliberada); el
motivo de rechazo es obligatorio y se limita a 1000 caracteres; 400 se muestra con el mensaje de la
API y 403 indica falta de permisos o clave inválida. Tras un cambio se invalida la caché de la run,
de la cola, de los leaderboards y récords del juego y de los PBs. En la API real solo aparecen los
roles `moderator` y `super-moderator` (comprobado en ~870 asignaciones); no hay rol de verificador
ni permisos por categoría.

### Funcionalidades que la API v1 **no** ofrece (y alternativa)

| Pedido | Situación | Alternativa implementada |
|---|---|---|
| Juegos "populares" | No hay ranking de popularidad | "Activos ahora": juegos de las runs verificadas más recientes (dato real), con aviso en la UI |
| Guías y recursos | No existen endpoints en v1 | Enlace a la página del juego y Discord de la comunidad |
| OAuth / login | No existe; solo API Key | Vinculación por API Key validada con `/profile` |
| Seguimiento de corredores/juegos | No hay suscripciones en la API | Seguimiento local con WorkManager + avisos locales |
| Comentarios de terceros en runs | No expuestos | Se muestra el comentario del corredor (`comment`) |
| Asignación de runs a moderadores | No existe: una run pendiente solo trae `"status": {"status": "new"}`; `examiner` aparece tras revisarla | Reparto sugerido determinista en el dispositivo (`ReviewAssignment`, rendezvous hashing) + quién revisó cada run (dato oficial) |

## Vídeos de YouTube (1.0.1)

Los enlaces de vídeo de las runs (`videos.links[].uri`) se reconocen con `YouTubeLink`
(`core:common`) y se reproducen con el **reproductor IFrame oficial** de YouTube en un WebView.
Siguiendo los
[requisitos mínimos de YouTube](https://developers.google.com/youtube/terms/required-minimum-functionality):
- el reproductor se identifica con el `Referer` `https://<applicationId>`, fijado con
  `loadDataWithBaseURL`, y con el mismo valor en `origin` y `widget_referrer`;
- no hay nada dibujado encima del reproductor;
- el reproductor mide 16:9 a ancho completo (más de 200×200 px);
- la reproducción automática solo empieza tras pulsar «Ver aquí», con el reproductor visible.

Los errores 100 (no disponible o privado) y 101/150 (el autor no permite incrustarlo) muestran un
aviso; «Abrir en YouTube» está siempre disponible. Otros dominios, como Twitch, se abren fuera.

## Modelos y particularidades

- **Embeds**: al embeber, un campo pasa de ID (`"game": "o1y9wo6q"`) a `{"data": {...}}`; las
  listas de IDs pasan a `{"data": [...]}`; un nivel vacío llega como `{"data": []}`. Se decodifican
  con `Embeds` (`core/network/.../dto/Embeds.kt`).
- **Jugadores embebidos**: lista mixta de usuarios (`rel=user`) e invitados (`rel=guest`, solo `name`).
- **Tiempos**: se usa `*_t` (segundos float) → milisegundos con redondeo. `primary` sigue el
  `ruleset.default-time`; los leaderboards indican su `timing`. Se muestran milisegundos si
  `ruleset.show-milliseconds` o si el tiempo tiene fracción.
- **Variables**: `values.values` (no el obsoleto `choices`); `is-subcategory` se usa como
  subcategoría (chips) y su valor por defecto se preselecciona.
- **Usuarios**: campos reales no documentados como `assets.icon/image` y `pronouns` se leen si existen.
- `ignoreUnknownKeys = true`: la API se amplía sin romper versiones.

## Autenticación

Cabecera `X-API-Key` (docs: `authentication.md`). La clave se pide al usuario (página
`https://www.speedrun.com/api/auth`), se valida con `GET /profile` antes de guardarla y solo se
adjunta a las peticiones marcadas como autenticadas. Si una clave se revoca, la API responde 403
y la app lo indica en Perfil y Ajustes.

## Límites, errores y reintentos

- **Rate limit**: 100 peticiones/minuto por IP; al excederlo la API responde **HTTP 420**.
  - Limitador cliente de ventana deslizante a **90 req/min** (`RateLimitInterceptor`) que espera
    en lugar de fallar.
  - `RetryInterceptor`: solo `GET`; reintenta 420, 429, 500, 502, 503, 504 y errores de E/S hasta 3
    veces con backoff exponencial (1 s, 2 s, 4 s + jitter), respetando `Retry-After` (máx. 30 s).
  - Debounce de 400 ms en búsquedas, `max` de página alto (40–200), embeds para evitar peticiones
    extra, caché con TTL y deduplicación.
  - El rastreador en segundo plano procesa como máximo 30 elementos por ejecución, con red
    disponible, batería no baja y backoff exponencial.
- **Mapeo de errores** (`ApiErrorMapper`): 401/403 → `Unauthorized`; 404 → `NotFound`;
  420/429 → `RateLimited`; 5xx → `Server`; E/S → `Network`; JSON inválido → `Parsing`.
- **User-Agent** descriptivo: `SpeedrunMobile/1.0 (Android)`, como recomienda la documentación.

## Paginación

`max` (1–200) + `offset`; la siguiente página existe si `pagination.links` contiene `rel=next`
(la API no da totales). Las listas usan scroll infinito.

## Formato LiveSplit (.lss)

Verificado con el código fuente de LiveSplit (`XMLRunSaver`, `Time.ToXml`, `Attempt.ToXml`,
`IndexedTime`): `Run version="1.7.0"`, `Segments/Segment` con `SplitTimes/SplitTime[@name="Personal
Best"]/RealTime`, `BestSegmentTime/RealTime`, `SegmentHistory/Time[@id]/RealTime`,
`AttemptHistory/Attempt[@id,@started,@ended]/RealTime`, tiempos TimeSpan `[-][d.]hh:mm:ss[.fffffff]`
y fechas `MM/dd/yyyy HH:mm:ss` UTC. Solo tiempo real; game time, iconos y auto splitters no se
importan. Otros formatos (splits.io, WSplit, Llanfair) no se implementan por no haber verificado
su especificación.
