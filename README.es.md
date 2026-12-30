# TetherProxy

**Proxy HTTP/HTTPS local para Android y escritorio.** Comparte la conexión de tu móvil o de tu ordenador con el portátil. Sin anuncios, sin root y sin relleno.

<p>
  <img src="docs/app-es.png" width="260" alt="TetherProxy para Android, estado activo (Español)">
  &nbsp;&nbsp;
  <img src="docs/app-en.png" width="260" alt="TetherProxy para Android, estado activo (English)">
</p>

[Read this in English / Lee esto en inglés](README.md)

## Qué hace

- Levanta un proxy HTTP/HTTPS en el puerto `8080` (configurable entre `1024` y `65535`).
- Acepta peticiones HTTP normales y túneles HTTPS mediante `CONNECT`; no descifra TLS.
- **App Android:** servicio en primer plano con notificación y acción **Detener**, así el proxy sigue activo con la pantalla apagada.
- **App de escritorio:** un único ejecutable Go con panel local integrado. No hace falta instalar Python, Node ni ningún runtime.
- Muestra el bloque exacto que hay que pegar en la máquina que usará el proxy (`HTTP_PROXY`, `HTTPS_PROXY`, `NO_PROXY`) con un botón **Copiar** que funciona.
- **5 idiomas** seleccionables con el botón de bandera: English (por defecto), Español, Français, Deutsch y Português. La elección se recuerda.
- Interfaz Signal oscura: un solo acento naranja, un estado enorme, una tira de enlace recta y sin pilas de tarjetas.
- Consumo cuidado en Android: wake lock según tráfico real, cierre de túneles inactivos, sin polling y sin WifiLock de alto rendimiento.
- Incluye la versión en Python puro como alternativa ligera para PC.

## Descarga

Los archivos están en [Releases](https://github.com/ElGsusete/tetherproxy/releases/latest), o usa la APK de [`dist/TetherProxy.apk`](dist/TetherProxy.apk).

| Plataforma | Archivo en Releases | Notas |
| --- | --- | --- |
| Android 8.0+ | `TetherProxy.apk` | Firmada con clave local de desarrollo; las versiones firmadas de este repo se instalan encima de las anteriores. |
| Windows x64 | `TetherProxy-desktop-windows-amd64.exe` | Un solo ejecutable portable. |
| Linux x64 | `TetherProxy-desktop-linux-amd64` | Dale permiso de ejecución (`chmod +x`). |
| macOS Intel | `TetherProxy-desktop-macos-amd64` | Compilación sin firma; permite su apertura en Gatekeeper si lo pide. |
| macOS Apple silicon | `TetherProxy-desktop-macos-arm64` | Compilación sin firma; permite su apertura en Gatekeeper si lo pide. |

`SHA256SUMS.txt` se publica junto a los archivos de la release.

<p>
  <img src="docs/desktop-es.png" width="260" alt="TetherProxy de escritorio, estado activo (Español)">
  &nbsp;&nbsp;
  <img src="docs/desktop-en.png" width="260" alt="TetherProxy de escritorio, estado activo (English)">
</p>

## Android (APK)

Requisitos: Android 8.0 o superior (API 26+).

### Instalación

1. Pasa `TetherProxy.apk` al móvil (USB, Descargas, Drive...).
2. Ábrela y permite instalar desde esa app si Android lo pide.
3. Abre **TetherProxy**.

### Uso desde el portátil (misma Wi-Fi o hotspot)

**Opción A: misma red Wi-Fi (recomendada, sin hotspot, menos batería y calor).** Conecta móvil y portátil a la misma Wi-Fi de confianza. El router debe permitir la comunicación entre dispositivos (sin aislamiento de clientes).

**Opción B: hotspot del móvil.** Activa los datos móviles y el hotspot, y conecta el portátil a él.

Después:

1. En TetherProxy pulsa **Activar proxy**. Acepta las notificaciones para ver el aviso permanente.
2. Pulsa **Quitar ahorro de batería** (la acción subrayada de la fila Batería) y permite que la app se ejecute en segundo plano. Así Android no corta el proxy con la pantalla bloqueada.
3. Copia el bloque que aparece en **EN EL PORTÁTIL**, por ejemplo:
   ```bat
   HTTP_PROXY=http://192.168.1.50:8080
   HTTPS_PROXY=http://192.168.1.50:8080
   NO_PROXY=localhost,127.0.0.1
   ```
   La IP depende de tu red (la IP Wi-Fi del móvil; en muchos hotspots es `192.168.43.1`). Usa siempre la que muestre la app.
4. En el portátil, edita `TetherProxy Laptop.cmd` con esa IP y ejecútalo:
   ```bat
   @echo off
   set "HTTP_PROXY=http://192.168.1.50:8080"
   set "HTTPS_PROXY=http://192.168.1.50:8080"
   set "NO_PROXY=localhost,127.0.0.1"
   opencode
   ```
5. Para parar, pulsa **Detener proxy** en la app o **Detener** en la notificación.

### Selector de idioma

Toca el botón de la bandera arriba a la derecha para abrir la hoja de idiomas. El idioma elegido se guarda y actualiza la notificación activa.

<img src="docs/language-picker.png" width="260" alt="Selector de idioma en Android">

### Batería y calor (Android)

Pensado para sesiones largas con la pantalla bloqueada:

- **Wake lock por tráfico real:** la CPU duerme mientras no circulan bytes, aunque queden conexiones HTTPS/WebSocket abiertas sin actividad. El wake lock parcial se coge cuando hay datos y se suelta 12 segundos después del último byte; se vuelve a coger en cuanto llegan datos nuevos.
- **Túneles idle cerrados:** las conexiones sin datos durante 10 minutos se cierran para liberar sockets e hilos.
- **Límite de recursos:** como máximo 64 conexiones de cliente simultáneas; las demás reciben `503 Service Unavailable` y se cierran.
- **Sin WifiLock de alto rendimiento:** no se fuerza la radio Wi-Fi a máxima potencia.
- **Sin polling:** los cambios de IP y red se gestionan con callbacks de `ConnectivityManager`, sin temporizadores periódicos.
- **Sin logs por petición** en release; la notificación solo se actualiza cuando algo cambia.
- Usar la **misma red Wi-Fi** evita por completo el consumo del punto de acceso hotspot. Lo que queda es el consumo normal de Wi-Fi/datos en reposo más el tráfico; el proceso del proxy está prácticamente inactivo.

## App de escritorio (Go)

La app de escritorio es un ejecutable independiente para Windows, Linux y macOS. Lleva integrados el panel web local y las fuentes IBM Plex, y usa el mismo diseño, los cinco idiomas y los mismos límites que Android.

1. Descarga el archivo de tu sistema desde Releases y ponlo en una carpeta donde puedas escribir.
2. Ejecútalo. Se abre una ventana de consola y el navegador carga el panel local.
3. Elige el puerto (`8080` por defecto) y pulsa **Activar proxy**. Permite el puerto en el cortafuegos del sistema si lo pide.
4. Usa el bloque de **EN ESTE PC** en este mismo ordenador, o cambia la dirección por la IP local de este PC para compartirlo con otros dispositivos de la red.
5. Pulsa **Cerrar app** o cierra la ventana de consola para parar el proxy y salir. Cerrar la pestaña del navegador no para el proxy.

Detalles:

- El panel solo escucha en `127.0.0.1`, en un puerto aleatorio y con un token aleatorio por ejecución. Las llamadas a la API exigen ese token, así que otros dispositivos de la red local no pueden controlar la app de escritorio.
- Los ajustes (`port` y `lang`) se guardan en `tetherproxy.config.json` junto al ejecutable. Borra el archivo para volver a los valores por defecto.
- Opciones: `-no-browser` imprime la URL del panel (`UI_URL=...`) en lugar de abrir el navegador, `-config <ruta>` usa otro archivo de configuración, `-host <dirección>` cambia la dirección de escucha del proxy (`0.0.0.0` por defecto) y `-version` muestra la versión.
- La app de escritorio no usa wake locks de Android; reenvía con el mismo manejo de `CONNECT`, límite de 64 conexiones y timeout de inactividad de 10 minutos.
- Las compilaciones no están firmadas. En Windows, SmartScreen puede pedir confirmación. En macOS, haz clic derecho y elige Abrir si Gatekeeper lo bloquea. En Linux, ejecuta `chmod +x` una vez.

<img src="docs/desktop-language.png" width="260" alt="Diálogo de idioma en escritorio">

## PC (alternativa en Python)

`pc/proxy.py` es un proxy HTTP/HTTPS autocontenido (Python 3.9+, solo librería estándar):

```powershell
python pc\proxy.py --host 0.0.0.0 --port 8080
```

- `--host` usa `0.0.0.0` por defecto (todas las interfaces).
- En Windows permite el puerto `8080` en el cortafuegos.
- En el portátil usa `pc\TetherProxy Laptop.cmd` con la IP del PC. `pc\TetherProxy PC.cmd` es un lanzador listo para Windows (edita la IP de dentro si hace falta).

<p>
  <img src="docs/architecture.svg" width="680" alt="Portátil o app hacia TetherProxy en el puerto 8080 y hacia internet">
</p>

## Compilar y probar

### APK de Android

Sin Gradle: se compila con las herramientas del SDK de Android (`aapt2`, `javac`, `d8`, `zipalign`, `apksigner`).

Requisitos:

- JDK 17 o superior (`JAVA_HOME`).
- Android SDK con `platforms/android-35` y `build-tools/35.0.0` (`ANDROID_SDK_ROOT`).
- Python 3 en el `PATH` para el pequeño paso de empaquetado de la APK.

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

Probar el núcleo del proxy en la JVM de escritorio:

```powershell
javac -encoding UTF-8 -d testclasses android\src\com\gsuse\tetherproxy\ProxyServer.java android\test\ProxyServerTest.java
java -cp testclasses ProxyServerTest 18080 30
# en otra terminal:
curl.exe -x http://127.0.0.1:18080 https://example.com/
```

### App de escritorio

Requisitos: Go 1.22 o superior. El módulo solo usa la biblioteca estándar.

```powershell
cd desktop
go vet ./...
go test ./...
go build -trimpath -ldflags "-s -w -X main.version=2.0" -o ..\dist\TetherProxy-desktop.exe .
```

Compilación cruzada desde cualquier sistema con `CGO_ENABLED=0` y `GOOS` / `GOARCH`, por ejemplo:

```powershell
$env:CGO_ENABLED = "0"; $env:GOOS = "linux"; $env:GOARCH = "amd64"
go build -trimpath -ldflags "-s -w -X main.version=2.0" -o ..\dist\TetherProxy-desktop-linux-amd64 .
```

Las pruebas cubren proxy HTTP plano, túneles `CONNECT`, rechazo de auto-bucle, límite de 64 conexiones con `503`, timeout de inactividad, peticiones mal formadas, persistencia de configuración, rutas de API protegidas por token, panel solo en loopback, inicio/parada/cierre y conflictos de puerto comodín.

### Integración continua

`.github/workflows/ci.yml` compila y prueba:

- La APK de Android en Windows, ejecuta el núcleo del proxy en la JVM contra HTTPS y sube la APK como artefacto.
- El módulo de escritorio en Ubuntu, Windows y macOS: `go vet`, `go test` y `go build`.

## Estructura del repositorio

```text
tetherproxy/
├── android/
│   ├── AndroidManifest.xml
│   ├── build-apk.ps1
│   ├── src/com/gsuse/tetherproxy/
│   │   ├── MainActivity.java
│   │   ├── LocaleHelper.java
│   │   ├── SegmentBarView.java
│   │   ├── LinkIndicatorView.java
│   │   ├── ProxyServer.java        # proxy HTTP/HTTPS en Java puro
│   │   └── ProxyService.java       # servicio en primer plano + consumo
│   ├── res/                        # layouts, drawables, iconos, fuentes, 5 idiomas
│   └── test/ProxyServerTest.java
├── desktop/
│   ├── go.mod
│   ├── main.go                     # opciones, abrir navegador, cierre
│   ├── app.go                      # ciclo del proxy + ajustes persistidos
│   ├── ui.go                       # panel en loopback + API con token
│   ├── internal/proxy/             # núcleo del proxy + pruebas Go
│   └── web/                        # HTML, CSS, JS, banderas y fuentes integrados
├── pc/
│   ├── proxy.py                    # alternativa en Python
│   ├── TetherProxy PC.cmd
│   └── TetherProxy Laptop.cmd
├── .github/workflows/ci.yml
├── dist/TetherProxy.apk
├── docs/
├── licenses/OFL-IBMPlex.txt
├── DESIGN.md
├── LICENSE
└── README.md / README.es.md
```

## Seguridad y limitaciones

- **Sin autenticación en el proxy:** mientras está activo, cualquier dispositivo que pueda alcanzarlo en tu hotspot o red local podría usarlo. Úsalo solo en tu propia red y páralo al terminar.
- **Panel de escritorio:** escucha en `127.0.0.1` con puerto aleatorio y token por ejecución. No expongas ese puerto ni compartas la URL con el token.
- **Solo TCP:** HTTP y HTTPS (`CONNECT`). No hace UDP, SOCKS ni VPN.
- **HTTPS sin inspección:** `CONNECT` es un relé TCP ciego; TetherProxy no descifra el tráfico.
- **Hotspot:** el móvil debe tener datos activos y el portátil estar conectado al hotspot del móvil o a la misma red.
- **Batería:** algunos fabricantes pueden cortar el servicio Android si no das permiso de notificaciones y quitas la optimización de batería a la app.
- **Puerto:** si `8080` está ocupado, cámbialo en la app y en los ajustes de proxy del cliente.
- **Firma:** los binarios de la release no están firmados ni notarizados; la APK de Android usa una clave local de desarrollo.
- No está en Google Play; se instala como APK.

## Probado

- **Android 2.0, emulador API 35 (Android 15, x86_64):** instalación limpia, inicio y parada desde la app, HTTP y HTTPS a través del proxy, copiar al portapapeles, rechazo de puerto inválido, pantalla de optimización de batería, los cinco idiomas, persistencia tras cerrar por completo, abrir y cerrar el diálogo, y escala de fuente del 200% con desplazamiento.
- **Consumo Android (compilación final 2.0):** sin wake lock `TetherProxy:traffic` tras 13 s en reposo; una petición HTTPS con la pantalla apagada devuelve 200; el tráfico sigue funcionando con el móvil bloqueado; al parar el servicio quedan 0 locks y 0 registros de servicio; la conexión simultánea número 65 recibe `HTTP/1.1 503 Service Unavailable`.
- **Núcleo del proxy en JVM de escritorio:** HTTP, HTTPS, POST, concurrencia, límite de 64 conexiones, timeout de túneles inactivos y parada limpia (comprobaciones de versiones anteriores; el núcleo Java no cambió).
- **Pruebas Go de escritorio:** `go test ./...` pasa en los dos paquetes, incluyendo reenvío HTTP, eco `CONNECT`, límite de conexiones con reutilización de hueco, timeout de inactividad, rechazo de auto-bucle, peticiones mal formadas, ida y vuelta de configuración, autenticación por token, estados de error y señal de cierre.
- **Panel de escritorio en Windows x64 con Chrome, ventana de 390x844:** inicio con puerto inválido y con puerto ocupado (ambos muestran error y se recuperan), inicio en un puerto libre, copiar el bloque exacto de configuración, cambio a los cinco idiomas en caliente, recarga manteniendo idioma, puerto y estado activo, parada, fallo de red simulado con Reintentar, estado de carga, diseños de 1280x800 y 320x568 sin desbordamiento horizontal, y Cerrar app con el proxy activo (el proceso sale y el puerto se cierra).
- **Tráfico real del proxy de escritorio:** HTTP y HTTPS por `127.0.0.1` y por la dirección de la red local devuelven 200.
- **CI:** los flujos compilan Android y prueban el módulo Go en Ubuntu, Windows y macOS; consulta la pestaña Actions para ver la última ejecución de tu commit.
- **Sin probar:** móvil Android físico, Doze real ni fabricantes que restringen servicios en segundo plano; los binarios de escritorio para Linux y macOS se compilan de forma cruzada en local y en CI, pero no se ejecutaron en esos sistemas aquí.

## Licencia

MIT © 2026 Jesús Sanz ([ElGsusete](https://github.com/ElGsusete))
