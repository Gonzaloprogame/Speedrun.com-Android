# Arquitectura

Clean Architecture + MVVM, modularizada por capas (`core/*`) y por funcionalidad (`feature/*`).

## Grafo de módulos

```
app ──► feature/* ──► core/ui ──► core/designsystem
  │         │    └──► core/navigation (rutas type-safe + AppNavigator)
  │         └───────► core/domain ──► core/model, core/common
  └──► core/data ──► core/network, core/database, core/datastore, core/domain
```

Reglas:
- **Una feature nunca depende de otra.** La navegación entre pantallas usa rutas
  `@Serializable` declaradas en `core:navigation` y la interfaz `AppNavigator`.
- `core:model`, `core:common` y `core:domain` son módulos **Kotlin/JVM puros** (sin Android):
  toda la lógica de negocio (timer, comparaciones, estadísticas, LSS, retos) se prueba en la JVM.
- `core:data` implementa las interfaces de repositorio del dominio y es el único módulo que
  conoce red, Room y DataStore. Las features solo ven interfaces.
- Convention plugins en `build-logic/` (`speedrun.android.feature`, `...library`, `...hilt`,
  `...room`, `speedrun.jvm.library`) y versiones centralizadas en `gradle/libs.versions.toml`.

| Módulo | Responsabilidad |
|---|---|
| `core:model` | Modelos de dominio (`Game`, `Leaderboard`, `Run`, `User`, `SplitSet`, `Attempt`, …). |
| `core:common` | `AppError`, `Resource` (dato + procedencia), relojes, formateo de tiempos, validación. |
| `core:domain` | Interfaces de repositorio; `TimerEngine`, `SplitComparator`, `AttemptFinalizer`, `MultiTimer`, `TimerRestorer`, `SplitStatistics`, `RunnerStatistics`, `ChallengeEvaluator`, `LiveSplitCodec`. |
| `core:network` | Retrofit + kotlinx.serialization, DTOs, decodificación de *embeds*, interceptores, mapeo de errores, mappers DTO→dominio. |
| `core:database` | Room: caché de respuestas, favoritos, historial, splits, intentos, sesión del timer, retos, carreras, avisos, estado de seguimiento. |
| `core:datastore` | Preferencias (DataStore) y API Key cifrada (Android Keystore AES-GCM). |
| `core:data` | Repositorios, `ResponseCache` (offline-first), `RequestDeduplicator`, `FollowTrackerImpl`, DI. |
| `core:designsystem` | Tema propio sobre Material 3 (colores, tipografía tabular, formas), componentes, gráficos Canvas. |
| `core:ui` | Componentes que conocen el modelo: estados de carga, banner de frescura, filas de leaderboard, mensajes de error localizados. |
| `core:navigation` | Rutas y `NavControllerNavigator` (abre solo enlaces http/https). |
| `core:testing` | Fakes de repositorios y relojes para tests. |
| `feature:moderation` | Cola de runs pendientes y revisión (verificar/rechazar) para moderadores, vía `ModerationRepository`. |
| `feature:onboarding` | Introducción del primer arranque (idioma, funcionamiento, vinculación por API Key); `MainActivity` la muestra mientras `onboardingCompleted` sea falso. |
| `feature:*` | home, games, categories, leaderboards, runs, runners, profile, favorites, settings, notifications, timer (+multijugador), splits, statistics, competitions. |

## Flujo de datos

```
Composable ─► ViewModel (StateFlow<UiState>) ─► interfaz de repositorio (domain)
                                                   │
                         RepositoryImpl (data) ◄───┘
                           ├─ ResponseCache ─► Room (cached_responses)
                           └─ SpeedrunApi (Retrofit) ─► OkHttp:
                                UserAgent → Retry/backoff → RateLimit → ApiKey (solo auth)
```

- Las pantallas consumen `LoadState<T>` (`Loading | Error | Content(data, freshness)`).
- `Resource<T>` indica si el dato viene de **red** o de **caché**, cuándo se obtuvo y si está
  **obsoleto** (fallo al refrescar). `FreshnessBanner` lo muestra en cada pantalla de datos.
- Los ViewModels no contienen lógica de negocio compleja: delegan en el dominio.

## Caché y modo offline

`ResponseCache.get(key, ttl, serializer, force, fetch)`:
1. Caché válida (< TTL) y sin forzar → se sirve (origen CACHE).
2. Si no → API; se guarda y se sirve (origen NETWORK).
3. Si la API falla y hay caché (de cualquier antigüedad) → se sirve marcada como obsoleta.
4. `404` nunca se enmascara con caché. Sin caché → `AppException`.

TTL: listas de juegos 6 h, ficha 12 h, récords 15 min, leaderboard 10 min, feed de runs 5 min,
run 30 min, usuario 1 h, PBs 15 min, plataformas/regiones 7 días, perfil 10 min, notificaciones
2 min. Peticiones idénticas simultáneas se agrupan (`RequestDeduplicator`).

## Timer

- **Fuente temporal**: `MonotonicClock` = `SystemClock.elapsedRealtimeNanos()` (monotónico,
  cuenta en reposo profundo, inmune a cambios de hora).
- `TimerState` es inmutable y guarda **marcas de tiempo**, no ticks: el tiempo actual es
  `now − start − pausas`. La UI solo *lee* el reloj en cada frame (`withFrameNanos`), así que la
  precisión no depende de la tasa de refresco ni se pierde con la pantalla apagada.
- **Autoguardado**: cada cambio se persiste en Room (`timer_session`) desde un scope de
  aplicación con escritura ordenada. Tras muerte del proceso se restaura; si hubo **reinicio del
  dispositivo** (cambia `wall − elapsedRealtime`) se restaura **pausado** en el último valor.
- Al reiniciar un intento: `AttemptFinalizer` calcula golds, PB e historial; se guarda en una
  transacción y se evalúan los retos vinculados.

## Seguridad

- API Key: AES-256-GCM con clave no exportable del Android Keystore; fichero DataStore excluido de
  backups y transferencias; solo se adjunta en endpoints marcados (`X-SM-Requires-Auth`), y se
  redacta en logs (logging BASIC solo en debug).
- Validación de entradas (formato de API Key, búsquedas, nombres, tiempos, ficheros ≤ 5 MB).
- Importación LSS con XML seguro (sin DTD ni entidades externas → sin XXE).
- Solo se abren URLs `http/https` procedentes de la API.
- Notificaciones: permiso `POST_NOTIFICATIONS` solicitado en tiempo de ejecución al activarlas.

## Pruebas

| Tipo | Dónde |
|---|---|
| Unitarias de dominio (timer, comparador, finalizador, multijugador, estadísticas, retos, LSS) | `core/domain/src/test` |
| Red con respuestas reales capturadas, MockWebServer, interceptores | `core/network/src/test` |
| Caché, deduplicación, rastreador de seguimiento, Room en memoria (Robolectric) | `core/data/src/test` |
| Integración con la API real (opt-in `-PliveApi=true`) | `core/data/.../LiveApiIntegrationTest.kt` |
| UI Compose (Robolectric) con capturas | `feature/*/src/test` |
| Auditoría visual de todas las pantallas (opt-in `-PuiAudit=true`) | `app/src/test/.../audit/ScreenAuditTest.kt` |
| Instrumentada (dispositivo) | `app/src/androidTest` |
