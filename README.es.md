# TetherProxy

**Proxy HTTP/HTTPS local para Android y PC.** Comparte la conexión de tu móvil o de tu ordenador con el portátil, sin anuncios, sin root y sin relleno.

<p>
  <img src="docs/app-es.png" width="280" alt="TetherProxy (Español)">
  &nbsp;&nbsp;
  <img src="docs/app-en.png" width="280" alt="TetherProxy (English)">
</p>

[Read this in English / Lee esto en inglés](README.md)

## Qué hace

- Levanta un proxy HTTP/HTTPS en el puerto `8080` (configurable entre `1024` y `65535`).
- Acepta peticiones HTTP normales y túneles HTTPS mediante `CONNECT` (sin descifrar TLS).
- En Android funciona como servicio en primer plano: puedes cerrar la app y el proxy sigue activo, con notificación y botón **Detener**.
- La app muestra el bloque exacto que hay que pegar en el portátil (`HTTP_PROXY`, `HTTPS_PROXY`, `NO_PROXY`).
- **5 idiomas** seleccionables arriba a la derecha: English (por defecto), Español, Français, Deutsch y Português. La elección se recuerda entre reinicios.
- Incluye el mismo proxy en Python puro para PC.
- Sin publicidad, sin telemetría, sin cuentas y sin permisos raros.

## Android (APK)

Descarga la APK: [`dist/TetherProxy.apk`](dist/TetherProxy.apk) o desde **Releases**.

Requisitos: Android 8.0 o superior (API 26+). La APK publicada está firmada con una clave local de desarrollo; si la compilas tú mismo la firma será distinta.

### Instalación

1. Pasa `TetherProxy.apk` al móvil.
2. Ábrela y permite instalar desde esa app si Android lo pide.
3. Abre **TetherProxy**.

### Uso con el hotspot del móvil

1. Activa los datos móviles y el **punto de acceso Wi-Fi (hotspot)**.
2. Conecta el portátil a ese hotspot.
3. En TetherProxy pulsa **Activar proxy**. Acepta las notificaciones para ver el aviso permanente.
4. Pulsa **Quitar ahorro de batería** y permite que la app se ejecute siempre en segundo plano.
5. Copia el bloque que aparece en **EN EL PORTÁTIL**. Ejemplo típico:
   ```bat
   HTTP_PROXY=http://192.168.43.1:8080
   HTTPS_PROXY=http://192.168.43.1:8080
   NO_PROXY=localhost,127.0.0.1
   ```
   La IP puede variar; usa siempre la que muestre la app.
6. En el portátil, edita `TetherProxy Laptop.cmd` con esa IP y ejecútalo:
   ```bat
   @echo off
   set "HTTP_PROXY=http://192.168.43.1:8080"
   set "HTTPS_PROXY=http://192.168.43.1:8080"
   set "NO_PROXY=localhost,127.0.0.1"
   opencode
   ```
7. Para parar, pulsa **Detener proxy** en la app o **Detener** en la notificación.

También funciona con móvil y portátil en la misma Wi-Fi: usa la IP local que muestre la app.

### Selector de idioma

Toca la pastilla con la bandera arriba a la derecha. El idioma elegido se guarda y también actualiza la notificación activa.

<img src="docs/language-picker.png" width="280" alt="Selector de idioma">

## PC (Python)

`pc/proxy.py` es un proxy HTTP/HTTPS autocontenido (Python 3.9+, solo librería estándar):

```powershell
python pc\proxy.py --host 0.0.0.0 --port 8080
```

- `--host` usa `0.0.0.0` por defecto (todas las interfaces).
- En Windows permite el puerto `8080` en el firewall.
- En el portátil usa `pc\TetherProxy Laptop.cmd` con la IP del PC. `pc\TetherProxy PC.cmd` es un lanzador listo para Windows (edita la IP de dentro si hace falta).

## Compilar la APK

Sin Gradle: se compila con las herramientas del SDK de Android (`aapt2`, `javac`, `d8`, `zipalign`, `apksigner`).

Requisitos:

- JDK 17 o superior (`JAVA_HOME`).
- Android SDK con `platforms/android-35` y `build-tools/35.0.0` (`ANDROID_SDK_ROOT`).

```powershell
$env:JAVA_HOME = "C:\ruta\al\jdk"
$env:ANDROID_SDK_ROOT = "C:\ruta\al\android-sdk"
powershell -ExecutionPolicy Bypass -File android\build-apk.ps1
```

Salida: `dist/TetherProxy.apk`.

Variables opcionales para firmar con tu propia clave:

| Variable | Descripción | Valor por defecto |
| --- | --- | --- |
| `TETHERPROXY_KEYSTORE` | Ruta del keystore | `build-local/tetherproxy-release.jks` (se crea solo) |
| `TETHERPROXY_KS_PASS` | Contraseña del keystore | `tetherproxy-local` |
| `TETHERPROXY_KEY_ALIAS` | Alias de la clave | `tetherproxy` |

> El keystore no se sube al repositorio. Guarda el tuyo si quieres publicar actualizaciones que se instalen encima de la anterior.

## Seguridad y limitaciones

- **Sin autenticación**: mientras el proxy está activo, cualquier dispositivo conectado a tu hotspot o red local podría usarlo. Úsalo solo en tu hotspot o en una red de confianza y páralo al terminar.
- **Solo TCP**: HTTP y HTTPS (`CONNECT`). No hace UDP, SOCKS ni VPN.
- **HTTPS sin inspección**: `CONNECT` es un relé TCP ciego; TetherProxy no descifra el tráfico.
- **Hotspot**: el móvil debe tener datos activos y el portátil estar conectado al hotspot del móvil o a la misma red.
- **Batería**: algunos fabricantes pueden cortar el servicio si no das permiso de notificaciones y quitas la optimización de batería a la app.
- **Puerto**: si `8080` está ocupado, cámbialo en la app y en el `.cmd` del portátil.
- No está en Google Play; se instala como APK.

## Probado

- Emulador Android 15 (API 35): instalación, inicio/parada desde la app y desde la notificación, flujo de permisos, optimización de batería, puerto inválido, puerto personalizado, tráfico real HTTP/HTTPS/POST, descarga de 100 KB, peticiones en paralelo y errores 400/502.
- Idiomas: English (por defecto), Español, Français, Deutsch y Português; cambio en caliente, persistencia tras cerrar la app y actualización del idioma de la notificación.
- Núcleo del proxy en JVM de escritorio.
- No probado en un móvil físico ni con operadores que restrinjan el hotspot.

## Licencia

MIT © 2026 Jesús Sanz ([ElGsusete](https://github.com/ElGsusete))
