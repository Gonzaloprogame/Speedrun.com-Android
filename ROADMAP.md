# Roadmap

Estado a 30/11/2026. "Verificado" significa compilado **y** cubierto por tests automáticos o
comprobado contra la API real; lo que no se ha podido probar en un dispositivo se indica.

## Entorno de desarrollo usado

- JDK 21, Gradle 8.14.3 (wrapper), AGP 8.13.2, Kotlin 2.2.21, KSP 2.2.21-2.0.4.
- compileSdk/targetSdk 36, minSdk 26.
- Compose BOM 2025.10.01, Hilt 2.57.2, Room 2.8.3, Navigation 2.9.5, WorkManager 2.10.5,
  Retrofit 2.11.0, OkHttp 4.12.0, kotlinx.serialization 1.9.0, Coil 3.3.0, DataStore 1.1.7.
- Sin KVM en el contenedor: **no se ha podido ejecutar la app en un emulador o dispositivo**.
  La UI se verificó con tests Compose sobre Robolectric (incluidas capturas).

## Fases

| Fase | Contenido | Estado |
|---|---|---|
| 1 | Proyecto Gradle modular, version catalog, convention plugins, design system, navegación, docs | ✅ Hecho |
| 2 | Cliente API, DTOs, embeds, interceptores (UA, API Key, rate limit, retry), caché offline, repositorios | ✅ Verificado (tests + API real) |
| 3 | Juegos, categorías, leaderboards (filtros, subcategorías, ordenación, comparación), runs | ✅ Hecho · leaderboard con test de UI |
| 4 | Corredores, perfil por API Key, favoritos, historial, ajustes | ✅ Hecho |
| 5 | Timer monotónico, splits, editor, LSS import/export, autoguardado/restauración | ✅ Verificado (tests de dominio + UI) |
| 6 | Estadísticas locales y oficiales, gráficos, comparación de intentos | ✅ Hecho · lógica con tests |
| 7 | Seguimiento con WorkManager, avisos locales, notificaciones Android, notificaciones oficiales | ✅ Hecho · lógica de detección con tests |
| 8 | Timer multijugador 2–4, competitivo/cooperativo, retos, historial de carreras | ✅ Hecho · lógica con tests |
| 9 | Tests, lint, APK debug, AAB release, CI | ✅ 61 tests en verde, lint sin errores, APK/AAB generados |

## Pruebas

- `./gradlew test`: 61 tests (dominio, red con fixtures reales, caché, Room/Robolectric,
  rastreador, UI Compose del timer y del leaderboard).
- `-PliveApi=true`: 2 tests de integración contra `https://www.speedrun.com/api/v1` (pasan).
- `lintDebug` en todos los módulos: 0 errores.
- `:app:assembleDebug`, `:app:assembleRelease` (R8) y `:app:bundleRelease`: correctos.

## Pendiente de verificar en dispositivo

- Recorrido completo de navegación (`AppSmokeTest` compila; requiere `connectedDebugAndroidTest`).
- Permiso y entrega real de notificaciones; ejecución periódica del worker.
- Selectores de archivo SAF (importar/exportar `.lss`).
- Cambio de idioma en caliente (AppCompat per-app locales) y tema claro.
- Build de release minificada en ejecución (reglas R8 para kotlinx.serialization y Retrofit
  incluidas, pero no probadas en dispositivo).

## Limitaciones conocidas / siguientes pasos

- La API v1 no ofrece guías, recursos, popularidad ni OAuth (ver `API_DOCUMENTATION.md`).
- El timer no usa servicio en primer plano: no lo necesita para la precisión (marcas de tiempo
  monotónicas persistidas), pero no muestra una notificación persistente con el tiempo.
- El estado de una carrera multijugador en curso sobrevive a cambios de configuración, no a la
  muerte del proceso (el timer individual sí).
- Las notificaciones abren la app en Inicio; faltan deep links a la pantalla concreta.
- Solo tiempo real en LSS; no se importan game time, iconos ni auto splitters. splits.io/WSplit
  no implementados.
- Envío de runs a speedrun.com (`POST /runs`) no implementado: requiere un flujo de formulario y
  validación por juego; los resultados locales nunca se presentan como oficiales.
- Diseños de dos paneles para tablet (actualmente: navigation rail + listas adaptadas).
- Firma de release: añadir `keystore.properties` para generar artefactos firmados.
