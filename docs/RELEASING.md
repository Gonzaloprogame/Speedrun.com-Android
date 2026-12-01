# Publicar una versión en GitHub

La app se distribuye como **APK firmado en GitHub Releases** (sin Google Play).

## Clave de firma

- Archivo `upload-keystore.jks` (alias `upload`), entregado aparte y **fuera de git**.
- Huella SHA-256 del certificado:
  `55:CD:4D:75:E4:7F:43:37:34:69:F0:D1:92:7A:1E:80:9B:F4:DD:3E:4D:71:25:F8:96:BE:1E:65:1B:8B:5C:2B`
- **Todas las versiones deben firmarse con esta misma clave**: Android solo instala una
  actualización encima si la firma coincide. Si se pierde, los usuarios tendrían que desinstalar
  (perdiendo sus splits) para instalar una app firmada con otra clave. Guarda el `.jks` y las
  contraseñas en un gestor de contraseñas y en una copia offline.
- Si algún día se publica en Google Play, se puede usar esta misma clave con Play App Signing.

## Configurar GitHub una sola vez

En el repositorio: *Settings → Secrets and variables → Actions → New repository secret*:

| Secreto | Valor |
|---|---|
| `UPLOAD_KEYSTORE_BASE64` | contenido de `upload-keystore.jks.base64.txt` |
| `UPLOAD_KEYSTORE_PASSWORD` | `storePassword` de `keystore.properties` |
| `UPLOAD_KEY_ALIAS` | `upload` |
| `UPLOAD_KEY_PASSWORD` | `keyPassword` de `keystore.properties` |

## Publicar una versión

1. Sube `versionCode` (+1) y `versionName` en `app/build.gradle.kts` y actualiza
   `docs/release-notes.md`.
2. Crea y sube un tag: `git tag v1.0.1 && git push origin v1.0.1` (o crea la release desde la web
   de GitHub con un tag nuevo `v1.0.1`).
3. El workflow **Release APK** ejecuta tests y lint, compila el APK firmado con R8 y lo adjunta a
   la release junto con su `.sha256`. También se puede relanzar a mano desde *Actions → Release APK
   → Run workflow* indicando el tag.

En local (con `keystore.properties` en la raíz): `./gradlew :app:assembleRelease` →
`app/build/outputs/apk/release/app-release.apk`.

## Quién puede descargarla

Las releases de un repositorio **privado** solo las ven sus colaboradores. Para que cualquiera
pueda descargar el APK hay dos opciones:

- Hacer público el repositorio (*Settings → General → Danger Zone → Change visibility*). No contiene
  secretos: la clave y `keystore.properties` están excluidos por `.gitignore`.
- O crear un repositorio público solo para releases y publicar ahí los APK.

Para que los usuarios reciban avisos de actualización pueden usar
[Obtainium](https://github.com/ImranR98/Obtainium) apuntando a la URL del repositorio público.
