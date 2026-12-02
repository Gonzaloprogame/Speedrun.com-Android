# Política de privacidad de Speedrun Mobile

Última actualización: 2 de diciembre de 2026

Speedrun Mobile es una aplicación independiente para consultar los datos públicos de speedrun.com y practicar speedruns con herramientas locales. No está afiliada ni respaldada por speedrun.com.

## Resumen

- La app no tiene servidor propio: el desarrollador no recibe, almacena ni vende ningún dato tuyo.
- No hay publicidad, analítica, seguimiento ni informes de errores de terceros.
- Tus splits, intentos, favoritos e historial se guardan solo en tu dispositivo.
- La API Key de speedrun.com es opcional, se cifra en el dispositivo y solo se envía a speedrun.com.

## Datos que se envían a speedrun.com

Para mostrar juegos, leaderboards, runs y corredores, la app hace peticiones a la API oficial de speedrun.com (https://www.speedrun.com/api/v1). Esas peticiones incluyen lo que buscas o abres (por ejemplo, el nombre de un juego) y, como cualquier conexión a internet, tu dirección IP y el identificador de la app ("SpeedrunMobile/1.0 (Android)"). Las imágenes se cargan desde las direcciones que devuelve la API. El tratamiento que haga speedrun.com de esos datos se rige por su propia política de privacidad.

## API Key de speedrun.com (opcional)

Puedes vincular tu cuenta pegando tu API Key personal de speedrun.com. La app nunca te pide tu contraseña.

- Se valida con speedrun.com antes de guardarla.
- Se guarda cifrada (AES-256-GCM) con una clave del Android Keystore que no puede salir del dispositivo.
- Se excluye de las copias de seguridad y de la transferencia a otro dispositivo.
- Solo se envía, en la cabecera X-API-Key y por HTTPS, a speedrun.com y únicamente en las peticiones que la necesitan: tu perfil, tus notificaciones oficiales y, si eres moderador, verificar o rechazar runs.
- Puedes borrarla en cualquier momento en Ajustes. Para invalidarla también en el servidor, regénérala en speedrun.com.

## Datos guardados en tu dispositivo

La app guarda localmente: tus preferencias (idioma, tema, timer), favoritos y elementos seguidos, historial de juegos, runs, corredores y leaderboards visitados, una caché de respuestas de la API para usarla sin conexión, tus conjuntos de splits, intentos, retos y carreras locales, y el estado del timer en curso. Estos datos no se envían al desarrollador.

Si compartes una tarjeta de tu PB o de una run, la imagen se genera en el dispositivo y solo se envía a la app que elijas en el menú de compartir.

Si tienes activada la copia de seguridad de Android, el sistema puede incluir estos datos locales (nunca la API Key) en la copia de tu cuenta de Google, según tu configuración.

## Permisos

- Internet y estado de la red: para consultar la API de speedrun.com y comprobar la conexión.
- Notificaciones (opcional): solo si activas el seguimiento, para avisarte de nuevos récords, PBs o cambios en lo que sigues. Las comprobaciones se hacen periódicamente en segundo plano con WorkManager, como máximo 30 peticiones por comprobación, y puedes desactivarlas en Ajustes.
- Vibración: respuesta háptica opcional del timer.

## Enlaces externos

Los vídeos, las páginas de speedrun.com y otros enlaces se abren en tu navegador o en la app correspondiente. Lo que ocurra allí depende de esos servicios.

## Vídeos de YouTube

Si pulsas «Ver aquí» en una run con un enlace de YouTube, la app carga dentro de la propia app el reproductor oficial de YouTube (youtube.com). Desde ese momento YouTube (Google) recibe tu dirección IP y los datos que necesite su reproductor, según la política de privacidad de Google. No se carga nada de YouTube hasta que pulsas el botón, y en Ajustes > Vídeos puedes desactivar esta función para abrir los vídeos fuera de la app.

## Uso de los datos de speedrun.com

Los datos de speedrun.com se publican bajo licencia CC BY-NC 4.0. La app los muestra con atribución, con fines no comerciales, no hace scraping y no usa los datos de leaderboards para entrenar modelos de inteligencia artificial.

## Menores

La app no está dirigida a menores de 13 años y no recoge datos personales de forma consciente de ningún usuario.

## Cómo borrar tus datos

Borra la API Key desde Ajustes, elimina favoritos, splits o historial desde la propia app, o borra todos los datos desinstalando la app o desde Ajustes de Android > Aplicaciones > Speedrun Mobile > Almacenamiento > Borrar datos.

## Cambios

Si esta política cambia, se publicará la nueva versión con su fecha de actualización en la app y en la ficha de Google Play.

## Contacto

Para cualquier consulta sobre privacidad, escribe al correo de contacto del desarrollador que aparece en la ficha de Speedrun Mobile en Google Play.
