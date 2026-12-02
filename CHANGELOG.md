# Cambios

## 1.0.3

- **Arreglado: la sesión de speedrun.com ya no se cierra sola.** Antes, tras cerrar la app o pasar
  un rato en segundo plano, Perfil y Ajustes aparecían sin vincular aunque la API Key seguía
  guardada: la app no la cargaba al arrancar de nuevo. Ahora se carga mientras se muestra la
  pantalla de inicio.
- **Más protección para la API Key.** Un fallo pasajero del almacén seguro de Android (por ejemplo,
  justo después de encender el móvil) ya no la borra: se reintenta. Solo se elimina si es
  imposible descifrarla, y en ese caso también se quita el «Vinculado como».

## 1.0.2

- **Botones físicos para el cronómetro.** Con el ajuste *Ajustes → Timer → Botones físicos*, o
  desde el menú del cronómetro:
  - **Split o iniciar:** subir volumen, botón de los auriculares, mandos Bluetooth (de selfie,
    clickers o mandos de juego), Intro o Espacio.
  - **Deshacer:** bajar volumen.
  - **Pausa:** la tecla de pausa.
  - Solo funciona con el cronómetro en pantalla y no cambia el volumen.
- **Vídeo de referencia flotante.** En una run, «Practicar con este vídeo» abre el cronómetro con
  ese vídeo (por ejemplo, el récord del mundo) en un reproductor flotante. Se puede arrastrar,
  agrandar o cerrar. También se puede pegar cualquier enlace de YouTube desde el menú del
  cronómetro.
- **Tarjetas para compartir.** Imagen de 1080×1350 con el estilo de la app:
  - **Tu PB:** desde el aviso de nuevo PB o desde el menú de cada conjunto de splits. Siempre
    lleva la etiqueta de resultado local.
  - **Una run de speedrun.com:** con el botón de compartir del detalle. Muestra el estado de
    verificación y la atribución.

## 1.0.1

- **Vídeos de YouTube dentro de la app.** En el detalle de una run y en la revisión de
  moderación, los enlaces de YouTube se reproducen en la propia app con el reproductor oficial de
  YouTube.
  - Respeta el segundo de inicio del enlace (`t=1m30s`) y tiene pantalla completa en horizontal.
  - Se pausa al salir de la app y solo reproduce un vídeo a la vez.
  - No se carga nada de YouTube hasta que pulsas «Ver aquí».
  - Si el autor no permite verlo fuera de YouTube, o el vídeo es privado, la app lo indica.
    Siempre está a mano «Abrir en YouTube».
  - Los enlaces de Twitch y de otras webs se siguen abriendo fuera.
- **Nuevo ajuste** *Ajustes → Vídeos* para desactivarlo.
- La política de privacidad incluye la nueva sección sobre YouTube.

## 1.0.0

Primera versión:
- Leaderboards, runs y corredores de speedrun.com.
- Timer con splits e importación/exportación LiveSplit.
- Estadísticas, carreras locales y retos.
- Seguimiento con avisos y herramientas de moderación.
