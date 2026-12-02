# Roadmap

Estado a 01/12/2026. "Verificado" significa compilado **y** cubierto por tests automáticos o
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
| 9 | Tests, lint, APK debug, AAB release, CI | ✅ 203 tests en verde, lint sin errores, APK/AAB generados |
| 10 | Auditoría visual previa a publicación (31 pantallas × 5 configuraciones) y corrección de bugs de UI | ✅ 113 capturas revisadas; ver abajo |
| 11 | Distribución: APK firmado en GitHub Releases (workflow por tag), política de privacidad en la app y en HTML, ficha y gráficos para una futura publicación en Play | ✅ APK 1.0.0 firmado; R8 conserva serializadores, Retrofit, Room y rutas (comprobado en el mapping) |

## 1.0.2

- **Botones físicos:** `HardwareKeyDispatcher` intercepta las teclas en `MainActivity`, solo con
  el cronómetro en pantalla y el ajuste activado. Consume la tecla completa para que no cambie el
  volumen e ignora las repeticiones por mantenerla pulsada.
- **Reproductor flotante:** se arrastra por su barra superior y nada se dibuja encima del vídeo,
  que mide como mínimo 200 px de alto.
- **Tarjetas para compartir:** se dibujan con Canvas a 1080×1350 y se comparten mediante
  FileProvider (`cache/shared`).
- **Pendiente de probar en dispositivo:**
  - los botones de auriculares y mandos Bluetooth reales;
  - el reproductor flotante con vídeo real;
  - el menú de compartir.

## 1.0.1

- Vídeos de YouTube dentro de la app (reproductor IFrame oficial en WebView, identificado con el
  `Referer` `https://<applicationId>` como exige YouTube; sin elementos sobre el reproductor;
  errores 100/101/150 con alternativa "Abrir en YouTube"). Ajuste para desactivarlo. Pendiente de
  probar en dispositivo: reproducción real y pantalla completa (Robolectric no ejecuta WebView).

## Pruebas

- `./gradlew test`: 203 tests (dominio, red con fixtures reales, caché, Room/Robolectric,
  rastreador, UI Compose de timer, leaderboard, moderación, onboarding y capturas).
- `-PuiAudit=true --tests '*ScreenAudit*'`: auditoría visual (113 capturas).
- `-PliveApi=true`: 2 tests de integración contra `https://www.speedrun.com/api/v1` (pasan).
- `lintDebug` en todos los módulos: 0 errores.
- `:app:assembleDebug`, `:app:assembleRelease` (R8) y `:app:bundleRelease`: correctos.

## Auditoría visual (01/12/2026)

Corregido tras revisar todas las pantallas en móvil pequeño, fuente 130 % y 200 %, tema claro y tablet:
- Textos partidos a mitad de palabra (pestañas, etiquetas de estadísticas, botones): `FitText`
  de una línea que reduce el tamaño en lugar de cortar.
- Tiempos grandes recortados (detalle de run, revisión, timer, carriles de carrera): ajuste automático.
- Timer en pantallas bajas: modo compacto (lista de segmentos siempre visible).
- Ajustes: chips de idioma/tema aplastados → `FlowRow`.
- Carril abandonado en carreras seguía contando: ahora muestra DNF.
- Plurales correctos (runs, pendientes, golds, retos, segmentos, intentos, seguidos).
- Textos en inglés sin traducir ("exactly 1", "Race", estado de run en avisos, "splits").
- Títulos largos en barras superiores, placeholders de búsqueda en dos líneas, iniciales que
  escalaban con la fuente del sistema, editor de splits apretado, configuración de carrera con estilo
  antiguo, navegación visible en pantallas de detalle, contenido estirado en tablet.

## Pendiente de verificar en dispositivo

- Recorrido completo de navegación (`AppSmokeTest` compila; requiere `connectedDebugAndroidTest`).
- Permiso y entrega real de notificaciones; ejecución periódica del worker.
- Selectores de archivo SAF (importar/exportar `.lss`).
- Cambio de idioma en caliente (AppCompat per-app locales) y tema claro.
- Build de release minificada en ejecución: R8 conserva serializadores, interfaz Retrofit, Room y
  rutas (comprobado en el `mapping.txt` y el dex), pero falta ejecutarla en un dispositivo
  (lista de comprobación en `docs/play-store/README.md`, sección 8).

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
- Firma: la clave de firma vive fuera del repositorio; CI firma con secretos (`docs/RELEASING.md`).
- Aviso de nuevas versiones dentro de la app: no implementado (con el repositorio privado la API
  de releases requiere autenticación); se puede usar Obtainium si el repositorio es público.
