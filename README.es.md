# TetherProxy

**Proxy HTTP/HTTPS local para Android y escritorio.** Comparte la conexión de tu móvil o de tu ordenador con el portátil. Sin anuncios, sin root y sin relleno.

[Read this in English / Lee esto en inglés](README.md)

## Capturas

**Android:** pantalla principal, cartel de bienvenida, guía interactiva resaltando el paso del puerto y selector de idioma.

<p>
  <img src="docs/app-es.png" width="160" alt="TetherProxy para Android, estado activo (Español)">
  <img src="docs/app-en.png" width="160" alt="TetherProxy para Android, estado activo (English)">
  <img src="docs/welcome-es.png" width="160" alt="Cartel de bienvenida con Hacer tutorial y Omitir">
  <img src="docs/tutorial-es.png" width="160" alt="Guía interactiva resaltando la fila del puerto">
  <img src="docs/language-picker.png" width="160" alt="Selector de idioma en Android">
</p>

**Escritorio:** panel de control local en su diseño de escritorio a dos columnas (1280x800) y diálogo de idioma. La app de escritorio es un único ejecutable portable, sin instalador.

<p>
  <img src="docs/desktop-es.png" width="420" alt="TetherProxy de escritorio a dos columnas, estado activo (Español)">
  <img src="docs/desktop-en.png" width="420" alt="TetherProxy de escritorio a dos columnas, estado activo (English)">
</p>
<p>
  <img src="docs/desktop-language.png" width="420" alt="Diálogo de idioma en escritorio con el panel a dos columnas detrás">
</p>

## Qué hace

- Levanta un proxy HTTP/HTTPS en el puerto `8080` (configurable entre `1024` y `65535`).
- Acepta peticiones HTTP normales y túneles HTTPS mediante `CONNECT`; no descifra TLS.
- **App Android:** servicio en primer plano con notificación y acción **Detener**, así el proxy sigue activo con la pantalla apagada.
- **App de escritorio:** un único ejecutable Go portable con panel local integrado. Sin instalador, sin permisos de administrador y sin instalar Python, Node ni ningún runtime.
- **Cartel de bienvenida y guía interactiva de primera vez en Android:** la primera vez que se abre la app (y una vez tras actualizar a 2.3), un cartel de bienvenida permite elegir **Hacer tutorial** u **Omitir**. El tutorial es una guía de 4 pasos sobre la pantalla real: primero resalta el campo del puerto editable, después los controles reales Activar proxy y Copiar, que pulsas de verdad. Solo responde el control resaltado (y la X para cerrar) y la guía se muestra una sola vez. Al cambiar de paso, el foco se desplaza al siguiente control con una transición breve, un pulso y un fundido del consejo.
- Muestra el bloque exacto que hay que pegar en la máquina que usará el proxy (`HTTP_PROXY`, `HTTPS_PROXY`, `NO_PROXY`) con una acción **Copiar** que funciona.
- **5 idiomas** seleccionables con el botón de bandera: English (por defecto), Español, Français, Deutsch y Português. La elección se recuerda.
- Interfaz Signal oscura: un solo acento naranja, un estado enorme, una tira de enlace recta y sin pilas de tarjetas. En un móvil de 360x800 dp con navegación de 3 botones, la pantalla principal cabe sin scroll.
- Consumo cuidado en Android: wake lock según tráfico real, cierre de túneles inactivos, sin polling y sin WifiLock de alto rendimiento.
- Incluye una versión en Python puro como alternativa ligera para PC.

## Descarga

Los archivos están en [Releases](https://github.com/ElGsusete/tetherproxy/releases/latest), o usa la APK de [`dist/TetherProxy.apk`](dist/TetherProxy.apk).

| Plataforma | Archivo en Releases | Notas |
| --- | --- | --- |
| Android 8.0+ | `TetherProxy.apk` | Versión 2.3 (versionCode 8). Firmada con la misma clave local que 2.2, 2.1, 2.0 y 1.3. |
| Windows x64 | `TetherProxy-desktop-windows-amd64.exe` | Un solo ejecutable portable. |
| Linux x64 | `TetherProxy-desktop-linux-amd64` | Dale permiso de ejecución (`chmod +x`). |
| macOS Intel | `TetherProxy-desktop-macos-amd64` | Compilación sin firma; permite su apertura en Gatekeeper si lo pide. |
| macOS Apple silicon | `TetherProxy-desktop-macos-arm64` | Compilación sin firma; permite su apertura en Gatekeeper si lo pide. |

`SHA256SUMS.txt` se publica junto a los archivos de la release.

## Android (APK)

Requisitos: Android 8.0 o superior (API 26+).

### Instalación y actualización

1. Pasa `TetherProxy.apk` al móvil (USB, Descargas, Drive...).
2. Ábrela y permite instalar desde esa app si Android lo pide.
3. Abre **TetherProxy**.

Instalar 2.3 encima de 2.2, 2.1, 2.0 o 1.3 funciona como una actualización normal: mismo paquete, misma clave de firma y versionCode mayor. Los ajustes, como el idioma y el puerto, se conservan. Tras actualizar desde 2.1 o anterior, el cartel de bienvenida y la guía de 4 pasos aparecen una vez; pulsa **Omitir** si ya conoces la app.

### Cartel de bienvenida y guía interactiva

La primera vez que se abre la app después de instalar o actualizar a 2.3, aparece un cartel de bienvenida sobre la pantalla principal con dos opciones:

- **Hacer tutorial** abre una guía interactiva de 4 pasos sobre la pantalla real. Oscurece todo, deja solo el control del paso actual con un borde naranja y bloquea el resto de la interfaz:
  1. **Puerto:** se resalta la fila PUERTO. El consejo explica que 8080 es el valor por defecto y que puedes cambiarlo en ese campo por cualquier número entre 1024 y 65535 antes de activar. Pulsa **Siguiente** para continuar.
  2. **Activar proxy:** solo responde el botón real Activar proxy (y la X para cerrar). Al pulsarlo arranca el proxy de verdad; la guía avanza cuando el servicio está activo. Si Android pide permiso para notificaciones, acéptalo. Si el puerto no se puede abrir, el consejo muestra el error y deja reintentar en el mismo botón.
  3. **Copiar:** solo responde la acción real Copiar. Al pulsarla se copia el bloque de configuración al portapapeles y la guía avanza.
  4. **Listo:** se resalta la tira de enlace y el consejo final explica dónde pegar el bloque copiado (terminal del portátil o ajustes de proxy de tus apps), que el proxy sigue activo al cerrar la app y dónde se quita el ahorro de batería. Pulsa **Entendido** para terminar.
- **Omitir**, la X durante la guía, el botón Atrás del sistema o tocar fuera del cartel de bienvenida cierran la incorporación sin hacer la guía.

Cuando se acepta un paso, el borde naranja se desliza desde el control anterior hasta el siguiente (300 ms) con un único pulso, el consejo se desvanece y el nuevo aparece deslizándose (unos 200 ms). El primer paso abre el foco desde el centro del objetivo y, al terminar, la capa se desvanece. Estas transiciones se ejecutan una vez por paso, nunca en bucle, y se omiten al instante si Android tiene activado Quitar animaciones o la escala de animación a 0.

La elección se guarda, así que ni el cartel ni la guía vuelven a aparecer; borra los datos de la app o reinstálala para verlos de nuevo. Con la fuente al 200 % el cartel de bienvenida cabe en pantalla y el consejo de la guía limita su altura, desplaza el texto por dentro y mantiene visible su botón.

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
4. En el portátil, usa esa dirección en los ajustes de proxy de tus apps o del sistema, o expórtala en una terminal:
   ```bat
   set HTTP_PROXY=http://192.168.1.50:8080
   set HTTPS_PROXY=http://192.168.1.50:8080
   set NO_PROXY=localhost,127.0.0.1
   ```
   En macOS o Linux usa `export` en lugar de `set`.
5. Para parar, pulsa **Detener proxy** en la app o **Detener** en la notificación.

### Selector de idioma

Toca el botón de la bandera arriba a la derecha para abrir la hoja de idiomas. El idioma elegido se guarda y actualiza la notificación activa.

### Diseño y desplazamiento

La columna principal se compactó en 2.1. En un móvil de 360x800 dp con navegación de 3 botones, todo el contenido de la barra superior al pie cabe en pantalla y el ScrollView no tiene nada que desplazar. Solo se desplaza cuando hace falta, por ejemplo con la fuente al 200 % o en pantallas más cortas, y el brillo de sobre-desplazamiento está desactivado.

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

La app de escritorio es un **único ejecutable portable** para Windows, Linux y macOS: sin instalador, sin permisos de administrador y sin runtime que instalar. Lleva integrados el panel web local y las fuentes IBM Plex, y usa el mismo diseño, los cinco idiomas y los mismos límites que Android.

1. Descarga el archivo portable de tu sistema desde Releases y ponlo en una carpeta donde puedas escribir.
2. Ejecútalo (doble clic en el `.exe` en Windows). Se abre una ventana de consola y el navegador carga el panel local.
3. Elige el puerto (`8080` por defecto) y pulsa **Activar proxy**. Permite el puerto en el cortafuegos del sistema si lo pide.
4. Usa el bloque de **EN ESTE PC** en este mismo ordenador, o cambia la dirección por la IP local de este PC para compartirlo con otros dispositivos de la red.
5. Pulsa **Cerrar app** o cierra la ventana de consola para parar el proxy y salir. Cerrar la pestaña del navegador no para el proxy.

Detalles:

- El panel solo escucha en `127.0.0.1`, en un puerto aleatorio y con un token aleatorio por ejecución. Las llamadas a la API exigen ese token, así que otros dispositivos de la red local no pueden controlar la app de escritorio.
- Los ajustes (`port` y `lang`) se guardan en `tetherproxy.config.json` junto al ejecutable. Borra el archivo para volver a los valores por defecto.
- Opciones: `-no-browser` imprime la URL del panel (`UI_URL=...`) en lugar de abrir el navegador, `-config <ruta>` usa otro archivo de configuración, `-host <dirección>` cambia la dirección de escucha del proxy (`0.0.0.0` por defecto) y `-version` muestra la versión.
- Desde 2.2, las ventanas de 960 px o más usan un diseño de escritorio a dos columnas: estado, Activar/Detener y tira de enlace a la izquierda; bloque de configuración, puerto y Cerrar app a la derecha. Las ventanas más estrechas mantienen una sola columna. El comportamiento del proxy no cambia.
- Los binarios 2.3 de escritorio se recompilan con la etiqueta de versión 2.3; el panel y la lógica del proxy son los mismos que en 2.2.
- La app de escritorio no usa wake locks de Android; reenvía con el mismo manejo de `CONNECT`, límite de 64 conexiones y timeout de inactividad de 10 minutos.
- Las compilaciones no están firmadas. En Windows, SmartScreen puede pedir confirmación. En macOS, haz clic derecho y elige Abrir si Gatekeeper lo bloquea. En Linux, ejecuta `chmod +x` una vez.

## PC (alternativa en Python)

`pc/proxy.py` es un proxy HTTP/HTTPS autocontenido (Python 3.9+, solo librería estándar):

```powershell
python pc\proxy.py --host 0.0.0.0 --port 8080
```

- `--host` usa `0.0.0.0` por defecto (todas las interfaces).
- En Windows permite el puerto `8080` en el cortafuegos.
- Apunta otros dispositivos a la IP local de este PC y al puerto `8080`, o usa `127.0.0.1:8080` en la misma máquina.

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

Salida: `dist/TetherProxy.apk` (versión 2.3, versionCode 8).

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
go build -trimpath -ldflags "-s -w -X main.version=2.3" -o ..\dist\TetherProxy-desktop.exe .
```

Compilación cruzada desde cualquier sistema con `CGO_ENABLED=0` y `GOOS` / `GOARCH`, por ejemplo:

```powershell
$env:CGO_ENABLED = "0"; $env:GOOS = "linux"; $env:GOARCH = "amd64"
go build -trimpath -ldflags "-s -w -X main.version=2.3" -o ..\dist\TetherProxy-desktop-linux-amd64 .
```

Las pruebas cubren proxy HTTP plano, túneles `CONNECT`, rechazo de auto-bucle, límite de 64 conexiones con `503`, timeout de inactividad, peticiones mal formadas, persistencia de configuración, rutas de API protegidas por token, panel solo en loopback, inicio/parada/cierre, conflictos de puerto comodín y señal de cierre.

### Integración continua

`.github/workflows/ci.yml` compila y prueba:

- La APK de Android en Windows, ejecuta el núcleo del proxy en la JVM contra HTTPS y sube la APK como artefacto.
- El módulo de escritorio en Ubuntu, Windows y macOS 15: `go vet`, `go test` y `go build`.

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
│   │   ├── TutorialOverlay.java     # bienvenida + guía interactiva de 4 pasos
│   │   ├── ProxyServer.java         # proxy HTTP/HTTPS en Java puro
│   │   └── ProxyService.java        # servicio en primer plano + consumo
│   ├── res/                         # layouts, drawables, iconos, fuentes, 5 idiomas
│   └── test/ProxyServerTest.java
├── desktop/
│   ├── go.mod
│   ├── main.go                      # opciones, abrir navegador, cierre
│   ├── app.go                       # ciclo del proxy + ajustes persistidos
│   ├── ui.go                        # panel en loopback + API con token
│   ├── internal/proxy/              # núcleo del proxy + pruebas Go
│   └── web/                         # HTML, CSS, JS, banderas y fuentes integrados
├── pc/
│   └── proxy.py                     # alternativa en Python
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

- **Android 2.3, emulador API 35 (Android 15, x86_64), compilación final:** actualización encima de 2.2 conservando ajustes. En una incorporación nueva aparece el cartel de bienvenida; Omitir lo cierra y guarda la elección; al reabrir no aparecen ni bienvenida ni guía. Hacer tutorial recorre los 4 pasos con transiciones animadas: primero se resalta la fila PUERTO y Siguiente desliza el foco hasta Activar proxy; los controles oscurecidos ignoran los toques; pulsar el botón resaltado Activar proxy arranca el servicio y avanza; pulsar la acción resaltada Copiar llena el portapapeles y avanza; Entendido desvanece la capa, guarda la elección y mantiene el proxy activo; al reabrir no vuelven ni bienvenida ni guía. Flujo completo comprobado en español; los textos de bienvenida y guía de los cinco idiomas están en la tabla de recursos de la APK con codificación correcta y sin referencias a scripts locales.
- **Animación y accesibilidad de la guía:** con las animaciones activadas se observaron el desplazamiento del foco, el pulso, el fundido del consejo y el fundido final, y el flujo de 4 pasos se completa. Con la escala de animación a 0 los mismos pasos aparecen y avanzan al instante sin animación. Con la fuente al 200 % el cartel de bienvenida cabe y la guía animada de 4 pasos se completa con el consejo desplazándose por dentro; con 360x800 dp y navegación de 3 botones caben el cartel, el paso del puerto y la guía, y la pantalla principal no tiene ningún nodo desplazable.
- **Funcionamiento y consumo Android (compilación final 2.3):** HTTP y HTTPS devuelven 200; sin wake lock `TetherProxy:traffic` tras 13 s en reposo; HTTPS con la pantalla apagada devuelve 200; la conexión simultánea número 65 recibe `HTTP/1.1 503 Service Unavailable`; tras parar quedan 0 locks y 0 registros de servicio; 0 crashes. El puerto inválido, la pantalla de batería y el cambio de idioma en la interfaz se comprobaron en las builds 2.1 y 2.2 con el mismo código de pantalla principal.
- **Límites Android conservados:** 64 conexiones simultáneas con 503, 12 s de gracia del wake lock por tráfico, túneles inactivos cerrados a los 10 minutos, sin polling y sin WifiLock de alto rendimiento; el código del servicio no cambió desde 2.0/2.1.
- **Pruebas Go de escritorio:** `go test ./...` y `go vet ./...` pasan en los dos paquetes, incluyendo reenvío HTTP, eco `CONNECT`, límite de conexiones con reutilización de hueco, timeout de inactividad, rechazo de auto-bucle, peticiones mal formadas, ida y vuelta de configuración, autenticación por token, estados de error, conflictos de puerto comodín y señal de cierre.
- **Escritorio 2.3 portable en Windows x64 con Chrome:** sin instalador; el ejecutable se abre directamente. A 1280x800 el panel usa el diseño a dos columnas dentro de un contenedor de 1040 px sin desbordamiento; inicio/parada, bloque exacto copiado al portapapeles, cambio a español en caliente, diálogo de idioma, aviso de copiado y Cerrar app funcionan. A 390x844 y 320x568 sigue en una sola columna sin desbordamiento horizontal. Las capturas de docs se tomaron de la build 2.3 a 1280x800.
- **Tráfico real del proxy de escritorio:** HTTP y HTTPS por `127.0.0.1` y por la dirección de la red local devolvieron 200 en las builds 2.0/2.1; el núcleo del proxy y su conexión con el servidor no cambian en 2.3.
- **CI:** el flujo compila Android y prueba el módulo Go en Ubuntu, Windows y macOS 15; consulta la pestaña Actions para ver la última ejecución.
- **Sin probar:** móvil Android físico, Doze real ni fabricantes que restringen servicios en segundo plano; los binarios de escritorio para Linux y macOS se compilan de forma cruzada y en CI, pero no se ejecutaron en esos sistemas aquí.

## Licencia

MIT © 2026 Jesús Sanz ([ElGsusete](https://github.com/ElGsusete))
