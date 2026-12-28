# Puente

**Proxy HTTP/HTTPS local para Android y PC.** Comparte la conexión de tu móvil o de tu ordenador con el portátil, sin anuncios, sin root y sin dependencias en la app.

<p>
  <img src="docs/app-start.png" width="290" alt="Puente detenido">
  &nbsp;&nbsp;
  <img src="docs/app-active.png" width="290" alt="Puente activo">
</p>

## Qué hace

- Levanta un proxy HTTP/HTTPS en el puerto `8080` (configurable entre `1024` y `65535`).
- Acepta peticiones HTTP normales y túneles HTTPS mediante `CONNECT` (sin descifrar TLS).
- En Android funciona como servicio en primer plano: puedes cerrar la app y el proxy sigue activo, con notificación y botón **Detener**.
- La app muestra directamente el bloque que hay que pegar en el portátil (`HTTP_PROXY`, `HTTPS_PROXY`, `NO_PROXY`).
- En PC incluye el mismo proxy en Python puro (solo librería estándar).
- Sin publicidad, sin telemetría, sin cuentas y sin permisos raros.

## Android (APK)

Descarga la APK: [`dist/Puente.apk`](dist/Puente.apk) o desde la pestaña **Releases**.

Requisitos: Android 8.0 o superior (API 26+). La APK está firmada con una clave local de desarrollo; si la compilas tú mismo la firma será distinta.

### Instalación

1. Pasa `Puente.apk` al móvil (cable, Descargas, Drive...).
2. Ábrela y permite instalar desde esa app si Android lo pide.
3. Abre **Puente**.

### Uso con el hotspot del móvil

1. Activa los datos móviles y el **punto de acceso Wi-Fi (hotspot)** del móvil.
2. Conecta el portátil a ese hotspot.
3. En **Puente** pulsa **Activar proxy**. Acepta las notificaciones para ver el aviso permanente.
4. Pulsa **Quitar ahorro de batería** y permite que la app se ejecute siempre en segundo plano. Así Android no corta el proxy con la pantalla apagada.
5. Copia el bloque que aparece en **EN EL PORTÁTIL**. Ejemplo típico:
   ```bat
   HTTP_PROXY=http://192.168.43.1:8080
   HTTPS_PROXY=http://192.168.43.1:8080
   NO_PROXY=localhost,127.0.0.1
   ```
   La IP puede variar según el móvil y la red; usa siempre la que muestre la app.
6. En el portátil, cambia la IP de `Puente Portatil.cmd` por la que muestre la app y ejecútalo:
   ```bat
   @echo off
   set "HTTP_PROXY=http://192.168.43.1:8080"
   set "HTTPS_PROXY=http://192.168.43.1:8080"
   set "NO_PROXY=localhost,127.0.0.1"
   opencode
   ```
7. Para parar, pulsa **Detener proxy** en la app o **Detener** en la notificación.

También funciona conectando móvil y portátil a la misma Wi-Fi: usa la IP local que muestre la app (normalmente la de `wlan0`).

## PC (Python)

`pc/proxy.py` es un proxy HTTP/HTTPS autocontenido (Python 3.9+, solo librería estándar):

```powershell
python pc\proxy.py --host 192.168.0.154 --port 8080
```

- Cambia `--host` por la IP local del PC o usa `0.0.0.0` para escuchar en todas las interfaces.
- En Windows permite el puerto `8080` en el firewall (con `0.0.0.0` el aviso suele saltar al arrancar).
- En el portátil usa `pc\Puente Portatil.cmd` con la IP del PC.

<p>
  <img src="docs/architecture.svg" width="680" alt="Puente: portátil -> proxy -> internet">
</p>

## Compilar la APK

No usa Gradle: se compila con las herramientas del SDK de Android directamente (`aapt2`, `javac`, `d8`, `zipalign`, `apksigner`).

Requisitos:

- JDK 17 o superior (`JAVA_HOME`).
- Android SDK con `platforms/android-35` y `build-tools/35.0.0` (`ANDROID_SDK_ROOT`).

```powershell
$env:JAVA_HOME = "C:\ruta\al\jdk"
$env:ANDROID_SDK_ROOT = "C:\ruta\al\android-sdk"
powershell -ExecutionPolicy Bypass -File android\build-apk.ps1
```

Salida: `dist/Puente.apk`.

Variables opcionales para firmar con tu propia clave:

| Variable | Descripción | Valor por defecto |
| --- | --- | --- |
| `PUENTE_KEYSTORE` | Ruta del keystore | `build-local/puente-release.jks` (se crea solo) |
| `PUENTE_KS_PASS` | Contraseña del keystore | `puente-local` |
| `PUENTE_KEY_ALIAS` | Alias de la clave | `puente` |

> El keystore no se sube al repositorio. Guarda el tuyo si quieres publicar actualizaciones que se instalen encima de la anterior.

### Probar el núcleo del proxy en el PC

```powershell
javac -encoding UTF-8 -d testclasses android\src\com\gsuse\puente\ProxyServer.java android\test\ProxyServerTest.java
java -cp testclasses ProxyServerTest 18080 30
# en otra terminal:
curl.exe -x http://127.0.0.1:18080 https://example.com/
```

## Estructura

```text
puente-proxy/
├── android/
│   ├── AndroidManifest.xml
│   ├── build-apk.ps1
│   ├── src/com/gsuse/puente/
│   │   ├── MainActivity.java
│   │   ├── ProxyServer.java        # proxy HTTP/HTTPS en Java puro
│   │   └── ProxyService.java       # servicio en primer plano
│   ├── res/                        # layout, drawables, iconos
│   └── test/ProxyServerTest.java
├── pc/
│   ├── proxy.py                    # proxy HTTP/HTTPS en Python
│   ├── Puente PC.cmd
│   └── Puente Portatil.cmd
├── dist/Puente.apk
├── docs/
├── LICENSE
└── README.md
```

## Seguridad y limitaciones

- **Sin autenticación**: mientras el proxy está activo, cualquier dispositivo conectado a tu hotspot o red local podría usarlo. Úsalo solo en tu hotspot o en una red de confianza y páralo al terminar.
- **Solo TCP**: HTTP y HTTPS (`CONNECT`). No hace UDP, SOCKS ni VPN.
- **HTTPS sin inspección**: el túnel `CONNECT` es un relé TCP ciego; Puente no descifra el tráfico.
- **Hotspot**: el móvil debe tener datos activos y el portátil estar conectado al hotspot del móvil o a la misma red.
- **Batería**: en algunos fabricantes Android puede cortar el servicio si no das permiso de notificaciones y quitas la optimización de batería a la app.
- **Puerto**: si `8080` está ocupado, cambia el puerto en la app y en el `.cmd` del portátil.
- No está publicado en Google Play; se instala como APK.

## Probado

- Emulador Android 15 (API 35, Google APIs, x86_64): instalación, inicio, permisos, notificación, detener desde la app y desde la notificación, puerto inválido, puerto personalizado y tráfico real HTTP, HTTPS, POST, descarga de 100 KB, peticiones en paralelo y errores 400/502.
- Núcleo del proxy en JVM de escritorio: HTTP, HTTPS, POST, concurrencia y parada limpia.
- No probado en un móvil físico ni con operadores que bloqueen el hotspot.

## Licencia

MIT © 2026 Jesús Sanz ([ElGsusete](https://github.com/ElGsusete))
