# TetherProxy

**Proxy HTTP/HTTPS local para Android y escritorio.** Comparte la conexión de tu móvil o de tu ordenador con el portátil. Sin anuncios, sin root y sin relleno.

[Read this in English / Lee esto en inglés](README.md)

## Capturas

**Android:** pantalla principal, Ayuda con el resumen de sesión y la prueba de conexión, guía de configuración del portátil (PAC y pasos manuales), cartel de bienvenida, guía interactiva resaltando el paso del puerto y selector de idioma.

<p>
  <img src="docs/app-es.png" width="160" alt="TetherProxy para Android, estado activo (Español)">
  <img src="docs/app-en.png" width="160" alt="TetherProxy para Android, estado activo (English)">
  <img src="docs/help-es.png" width="160" alt="Hoja de Ayuda con resumen de sesión, prueba de conexión y lista de comprobación (Español)">
  <img src="docs/guide-es.png" width="160" alt="Guía de configuración del portátil con URL PAC y pasos manuales (Español)">
</p>
<p>
  <img src="docs/welcome-es.png" width="160" alt="Cartel de bienvenida con Hacer tutorial y Omitir">
  <img src="docs/tutorial-es.png" width="160" alt="Guía interactiva resaltando la fila del puerto">
  <img src="docs/language-picker.png" width="160" alt="Selector de idioma en Android">
</p>

**Escritorio:** panel de control local en su diseño de escritorio a dos columnas (1280x800) con la consola de solo lectura integrada, y diálogo de idioma. La app de escritorio es un único ejecutable portable, sin instalador; en Windows abre solo el panel, sin ventana de terminal.

<p>
  <img src="docs/desktop-es.png" width="420" alt="TetherProxy de escritorio a dos columnas con consola integrada, estado activo (Español)">
  <img src="docs/desktop-en.png" width="420" alt="TetherProxy de escritorio a dos columnas con consola integrada, estado activo (English)">
</p>
<p>
  <img src="docs/desktop-language.png" width="420" alt="Diálogo de idioma en escritorio con el panel a dos columnas detrás">
</p>

**Icono de la app (2.4.2):** icono adaptativo negro cálido con cuatro esquinas crema enmarcando el enlace naranja, más una capa monocroma para los iconos temáticos de Android 13+. El mismo símbolo se usa en el icono de notificación, en el ejecutable de Windows y en el favicon del panel de escritorio.

<p>
  <img src="docs/icon.png" width="96" alt="Icono de la app TetherProxy">
</p>

## Qué hace

- Levanta un proxy HTTP/HTTPS en el puerto `8080` (configurable entre `1024` y `65535`).
- Acepta peticiones HTTP normales y túneles HTTPS mediante `CONNECT`; no descifra TLS.
- **App Android:** servicio en primer plano con notificación y acción **Detener**, así el proxy sigue activo con la pantalla apagada.
- **App de escritorio:** un único ejecutable Go portable con panel local integrado. Sin instalador, sin permisos de administrador y sin instalar Python, Node ni ningún runtime.
- **Escritorio 2.5: consola integrada y sin ventana de terminal en Windows:** el `.exe` se compila como app gráfica, así que al hacer doble clic solo se abre el panel en el navegador. El panel añade una consola visual de solo lectura entre las columnas y el pie: inicio de la app, arranque y parada del proxy, errores de puerto ocupado, peticiones HTTP (método, URL, estado, duración y bytes) y túneles CONNECT (apertura y cierre con totales), con una acción **LIMPIAR**. Guarda las últimas 120 líneas solo en memoria, nunca escribe en disco, no tiene prompt ni entrada de órdenes y se actualiza una vez por segundo solo mientras la pestaña está visible. Al volver a ejecutar el `.exe` se reabre el panel existente en lugar de iniciar una segunda instancia oculta.
- **Nuevo icono de la app (2.4.2):** el icono de lanzador es ahora un marco abierto crema (cuatro esquinas) alrededor del enlace naranja sobre negro cálido, con una capa monocroma para los iconos temáticos de Android 13+. El icono de notificación usa la misma silueta; el ejecutable de Windows y el favicon del panel de escritorio llevan el mismo diseño. El antiguo icono azul de flechas y sus PNG heredados se eliminaron.
- **Fila PUERTO más limpia (2.4.2):** se quitó la pequeña raya que aparecía bajo el número de puerto en Android. Solo queda la línea fina de lado a lado que separa PUERTO de BATERÍA, y el valor sigue siendo editable al tocarlo.
- **Cartel de bienvenida y guía interactiva de primera vez en Android:** la primera vez que se abre la app (y una vez tras actualizar desde 2.1 o anterior; la incorporación llegó en 2.3), un cartel de bienvenida permite elegir **Hacer tutorial** u **Omitir**. El tutorial es una guía de 4 pasos sobre la pantalla real: primero resalta el campo del puerto editable, después los controles reales Activar proxy y Copiar, que pulsas de verdad. Solo responde el control resaltado (y la X para cerrar) y la guía se muestra una sola vez. Al cambiar de paso, el foco se desplaza al siguiente control con una transición breve, un pulso y un fundido del consejo. En 2.4 el paso final también señala **?** para Ayuda y **GUÍA** para los pasos del portátil, y la guía se puede repetir desde Ayuda.
- **Ayuda y diagnóstico en Android (2.4):** el botón **?** de la barra superior abre Ayuda. Muestra el **resumen de la sesión actual** (`CONEXIONES n · DATOS x MB · TIEMPO x min`, reiniciado en cada arranque del proxy y actualizado una vez por segundo solo mientras Ayuda está abierta), un botón **Probar conexión** que hace una petición a `https://example.com/` a través del proxy local, una lista de comprobación de proxy, red local, notificaciones y batería con acciones directas (abrir ajustes de notificaciones, quitar la optimización de batería), consejos si el portátil no conecta y **Volver a ver la guía**.
- **Guía del portátil y PAC (2.4):** **GUÍA** bajo el bloque de configuración abre una sola hoja con la URL PAC automática (`http://IP_DEL_MOVIL:PUERTO/proxy.pac`) y **COPIAR URL**, seguida de pasos manuales para Windows, macOS, Linux y apps/terminal. El archivo PAC lo sirve el propio proxy en el mismo puerto (`GET`/`HEAD /proxy.pac`), sin puerto, servicio ni trabajo en segundo plano adicional; los nombres locales, las redes privadas y la dirección del propio móvil van `DIRECT` y el host del proxy sale de una cabecera `Host` saneada. El proxy Go de escritorio sirve el mismo endpoint PAC.
- **Sugerencia de puerto ocupado (2.4):** si el puerto ya está en uso, bajo el error aparece la acción subrayada **Usar N**; con un toque cambia al siguiente puerto libre y arranca el proxy.
- **Compartir configuración (2.4):** **COMPARTIR** envía el mismo bloque de configuración con la hoja de compartir de Android (si no hay destino, lo copia al portapapeles).
- Muestra el bloque exacto que hay que pegar en la máquina que usará el proxy (`HTTP_PROXY`, `HTTPS_PROXY`, `NO_PROXY`) con una acción **Copiar** que funciona.
- **5 idiomas** seleccionables con el botón de bandera: English (por defecto), Español, Français, Deutsch y Português. En la primera ejecución Android toma el idioma del sistema del móvil si es uno de los cinco (incluidos los ajustes de idioma por app) y si no usa inglés; la elección de la bandera se recuerda y no se sobrescribe.
- Interfaz Signal oscura: un solo acento naranja, un estado enorme, una tira de enlace recta y sin pilas de tarjetas. En un móvil de 360x800 dp con navegación de 3 botones, la pantalla principal sigue cabiendo sin scroll tras las novedades de 2.4.
- Consumo cuidado en Android: wake lock según tráfico real, cierre de túneles inactivos, sin polling y sin WifiLock de alto rendimiento.
- Incluye una versión en Python puro como alternativa ligera para PC.

## Descarga

Los archivos están en [Releases](https://github.com/ElGsusete/tetherproxy/releases/latest), o usa la APK de [`dist/TetherProxy.apk`](dist/TetherProxy.apk).

| Plataforma | Archivo en Releases | Notas |
| --- | --- | --- |
| Android 8.0+ | `TetherProxy.apk` | Versión 2.5.0 (versionCode 12). Firmada con la misma clave local que 2.4.2, 2.4, 2.3, 2.2, 2.1, 2.0 y 1.3. |
| Windows x64 | `TetherProxy-desktop-windows-amd64.exe` | Un solo ejecutable portable; sin ventana de consola (vuelve a ejecutarlo para reabrir el panel). |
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

Instalar 2.5.0 encima de 2.4.2, 2.4, 2.3, 2.2, 2.1, 2.0 o 1.3 funciona como una actualización normal: mismo paquete, misma clave de firma y versionCode mayor. Los ajustes, como el idioma y el puerto, se conservan, actualizar desde 2.3 o posterior no repite la bienvenida y 2.5.0 mantiene todas las funciones Android de 2.4.2 (icono nuevo, fila PUERTO más limpia, Ayuda, guía, PAC y compartir). En Android 2.5.0 solo cambia la etiqueta de versión; la app de escritorio añade la consola integrada de solo lectura y la compilación de Windows sin consola. Tras actualizar desde 2.1 o anterior, el cartel de bienvenida y la guía de 4 pasos aparecen una vez; pulsa **Omitir** si ya conoces la app.

### Cartel de bienvenida y guía interactiva

La primera vez que se abre la app después de instalar (o después de actualizar desde 2.1 o anterior), aparece un cartel de bienvenida sobre la pantalla principal con dos opciones:

- **Hacer tutorial** abre una guía interactiva de 4 pasos sobre la pantalla real. Oscurece todo, deja solo el control del paso actual con un borde naranja y bloquea el resto de la interfaz:
  1. **Puerto:** se resalta la fila PUERTO. El consejo explica que 8080 es el valor por defecto y que puedes cambiarlo en ese campo por cualquier número entre 1024 y 65535 antes de activar. Pulsa **Siguiente** para continuar.
  2. **Activar proxy:** solo responde el botón real Activar proxy (y la X para cerrar). Al pulsarlo arranca el proxy de verdad; la guía avanza cuando el servicio está activo. Si Android pide permiso para notificaciones, acéptalo. Si el puerto no se puede abrir, el consejo muestra el error y deja reintentar en el mismo botón.
  3. **Copiar:** solo responde la acción real Copiar. Al pulsarla se copia el bloque de configuración al portapapeles y la guía avanza.
  4. **Listo:** se resalta la tira de enlace y el consejo final indica pegar el bloque en el portátil en la misma Wi-Fi, que el proxy sigue activo al cerrar la app, que **?** abre Ayuda con el resumen de la sesión y la batería, y que **GUÍA** muestra los pasos para Windows, macOS y Linux. Pulsa **Entendido** para terminar.
- **Omitir**, la X durante la guía, el botón Atrás del sistema o tocar fuera del cartel de bienvenida cierran la incorporación sin hacer la guía.

Cuando se acepta un paso, el borde naranja se desliza desde el control anterior hasta el siguiente (300 ms) con un único pulso, el consejo se desvanece y el nuevo aparece deslizándose (unos 200 ms). El primer paso abre el foco desde el centro del objetivo y, al terminar, la capa se desvanece. Estas transiciones se ejecutan una vez por paso, nunca en bucle, y se omiten al instante si Android tiene activado Quitar animaciones o la escala de animación a 0.

La elección se guarda, así que ni el cartel ni la guía vuelven a aparecer; borra los datos de la app o reinstálala para verlos de nuevo, o abre Ayuda y pulsa **Volver a ver la guía** para repetir el tutorial de 4 pasos. Con la fuente al 200 % el cartel de bienvenida cabe en pantalla y el consejo de la guía limita su altura, desplaza el texto por dentro y mantiene visible su botón.

### Ayuda, resumen de sesión y diagnóstico (2.4)

Toca el botón **?** de la barra superior (tiene la misma forma cuadrada con borde que el botón de bandera) para abrir Ayuda. Es una hoja desplazable limitada a la altura de pantalla menos 96 dp con estas secciones:

- **Sesión actual:** la etiqueta naranja `SESIÓN ACTUAL` y una línea monoespaciada `CONEXIONES n · DATOS x MB · TIEMPO x min`, con etiquetas en gris, valores en crema negrita y separadores naranjas. Con el proxy detenido muestra una frase. Los contadores incluyen solo conexiones de cliente atendidas por el proxy y bytes retransmitidos, empiezan en cero en cada arranque del proxy y se actualizan una vez por segundo solo mientras Ayuda está abierta y la app en primer plano.
- **Comprobación:** **Probar conexión** envía una única petición a `https://example.com/` a través de `127.0.0.1:<puerto>` con 7 s de timeout en un hilo en segundo plano e indica si el proxy responde y tiene salida a internet o si está detenido. La lista inferior muestra estado del proxy, IP local, permiso de notificaciones y optimización de batería; si algo necesita atención aparece una acción subrayada: **Ajustes** para notificaciones o **Quitar** para la batería. Al volver de los ajustes del sistema las filas se actualizan.
- **Solución de problemas:** un párrafo corto para cuando el portátil no conecta y **Volver a ver la guía** para repetir el tutorial de bienvenida.

La hoja de Ayuda sigue el mismo diseño Signal oscuro que el resto de la app: etiquetas de sección mono naranjas, líneas finas, solo IBM Plex y acciones de 44 dp o más.

### Guía del portátil y PAC (2.4)

Toca **GUÍA** bajo el bloque de configuración para abrir **Configura el portátil**:

- **Más fácil: automático (PAC):** muestra `http://IP_DEL_MOVIL:PUERTO/proxy.pac` con **COPIAR URL**. Pega esa dirección en la configuración automática de proxy del sistema (script de configuración). Con el proxy detenido, la URL previsualiza el puerto actual y la primera IP local; si no hay red local muestra el mensaje de sin red y copiar queda desactivado.
- **O configura a mano:** pasos cortos para Windows, macOS, Linux y apps/terminal. La guía es contenido estático en cinco idiomas y se desplaza por dentro en tamaños de letra grandes.

El archivo PAC lo sirve el proxy existente en el mismo puerto, `GET` o `HEAD /proxy.pac`, solo mientras el proxy está activo. No añade puerto, servicio ni trabajo periódico. El script devuelve `PROXY <host>:<puerto>; DIRECT` para destinos normales y `DIRECT` para nombres simples, `localhost`, `127.*`, `10.*`, `192.168.*`, `172.16.*` a `172.31.*`, `169.254.*`, `*.local` y la propia dirección del proxy. La dirección del proxy sale de la cabecera `Host` de la petición después de sanearla (solo caracteres de nombre de host), así que una cabecera mal formada cae a `127.0.0.1`.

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
   En macOS o Linux usa `export` en lugar de `set`. También puedes tocar **GUÍA** en la app y usar la URL PAC para la configuración automática o los pasos de cada sistema que aparecen ahí.
5. Para parar, pulsa **Detener proxy** en la app o **Detener** en la notificación.

Si el puerto está ocupado al pulsar Activar, la línea de error ofrece **Usar N** con el siguiente puerto libre; tócalo para cambiar y arrancar en un paso. Toca **COMPARTIR** bajo el bloque de configuración para enviar el mismo bloque a otra app con la hoja de compartir de Android.

### Selector de idioma

Toca el botón de la bandera arriba a la derecha para abrir la hoja de idiomas. En la primera ejecución la app toma el idioma del sistema del móvil cuando es inglés, español, francés, alemán o portugués (incluidos los ajustes de idioma por app) y si no usa inglés. El idioma elegido se guarda, actualiza la notificación activa y no se sobrescribe con cambios posteriores del sistema.

### Diseño y desplazamiento

La columna principal se compactó en 2.1 y de nuevo en 2.4 para que el botón de Ayuda y la fila GUÍA / COMPARTIR quepan dentro del bloque de configuración en lugar de añadir filas a la pila de ajustes. En 2.4.2 se quitó la pequeña raya bajo el valor del puerto; bajo PUERTO solo queda la línea fina de lado a lado que lo separa de la fila Batería. En un móvil de 360x800 dp con navegación de 3 botones, todo el contenido de la barra superior al pie sigue cabiendo en pantalla y el ScrollView no tiene nada que desplazar. Solo se desplaza cuando hace falta, por ejemplo con la fuente al 200 %, en pantallas más cortas o cuando aparece la sugerencia de puerto ocupado, y el brillo de sobre-desplazamiento está desactivado. Las hojas de Ayuda y de la guía limitan su altura y se desplazan por dentro con letra grande.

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
2. Ejecútalo (doble clic en el `.exe` en Windows). En Windows no se abre ninguna ventana de terminal: el navegador carga directamente el panel local. En Linux y macOS se abre una terminal que muestra la URL del panel.
3. Elige el puerto (`8080` por defecto) y pulsa **Activar proxy**. Permite el puerto en el cortafuegos del sistema si lo pide.
4. Usa el bloque de **EN ESTE PC** en este mismo ordenador, o cambia la dirección por la IP local de este PC para compartirlo con otros dispositivos de la red.
5. Pulsa **Cerrar app** en el panel para parar el proxy y salir (en Linux y macOS también puedes cerrar la terminal). Cerrar la pestaña del navegador no para el proxy; en Windows, vuelve a ejecutar el archivo para reabrir el panel existente.

Detalles:

- El panel solo escucha en `127.0.0.1`, en un puerto aleatorio y con un token aleatorio por ejecución. Las llamadas a la API exigen ese token, así que otros dispositivos de la red local no pueden controlar la app de escritorio.
- Los ajustes (`port` y `lang`) se guardan en `tetherproxy.config.json` junto al ejecutable. Borra el archivo para volver a los valores por defecto.
- Opciones: `-no-browser` imprime la URL del panel (`UI_URL=...`) en lugar de abrir el navegador, `-config <ruta>` usa otro archivo de configuración, `-host <dirección>` cambia la dirección de escucha del proxy (`0.0.0.0` por defecto) y `-version` muestra la versión. En la compilación gráfica de Windows estas opciones siguen imprimiendo cuando la salida va redirigida o el ejecutable se lanza desde una terminal; al hacer doble clic no se abre consola.
- Desde 2.2, las ventanas de 960 px o más usan un diseño de escritorio a dos columnas: estado, Activar/Detener y tira de enlace a la izquierda; bloque de configuración, puerto y Cerrar app a la derecha. Las ventanas más estrechas mantienen una sola columna. El comportamiento del proxy no cambia.
- Los binarios 2.5.0 de escritorio llevan la etiqueta de versión 2.5.0. El proxy Go y el endpoint PAC no cambian respecto a 2.4; el icono y el favicon de 2.4.2 se mantienen, y Windows añade la compilación gráfica sin consola, la reapertura del panel con una sola instancia y la consola integrada de solo lectura. Linux y macOS mantienen la compilación con terminal y el mismo panel con la consola integrada.
- La consola es solo visual: no hay prompt, entrada ni ejecución de órdenes. Muestra las URL y hosts proxificados en la memoria del panel local (últimas 120 líneas), nunca escribe en disco, se actualiza una vez por segundo solo mientras la pestaña está visible y su acción LIMPIAR vacía el búfer.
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

Salida: `dist/TetherProxy.apk` (versión 2.5.0, versionCode 12).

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
go build -trimpath -ldflags "-s -w -H=windowsgui -X main.version=2.5.0" -o ..\dist\TetherProxy-desktop.exe .
```

`-H=windowsgui` es necesario en Windows para compilar el ejecutable sin consola; Go rechaza esa opción del enlazador en otros sistemas.

Compilación cruzada desde cualquier sistema con `CGO_ENABLED=0` y `GOOS` / `GOARCH`, por ejemplo:

```powershell
$env:CGO_ENABLED = "0"; $env:GOOS = "linux"; $env:GOARCH = "amd64"
go build -trimpath -ldflags "-s -w -X main.version=2.5.0" -o ..\dist\TetherProxy-desktop-linux-amd64 .
```

Las pruebas cubren proxy HTTP plano, túneles `CONNECT`, rechazo de auto-bucle, límite de 64 conexiones con `503`, timeout de inactividad, peticiones mal formadas, persistencia de configuración, rutas de API protegidas por token, panel solo en loopback, inicio/parada/cierre, conflictos de puerto comodín, el archivo PAC en el puerto del proxy, el saneado de la cabecera `Host` del PAC, que las peticiones PAC no cuentan como túneles, los eventos HTTP y CONNECT del proxy con estado, bytes y duración, y el registro de consola con su endpoint protegido para limpiarlo.

### Integración continua

`.github/workflows/ci.yml` compila y prueba:

- La APK de Android en Windows, ejecuta el núcleo del proxy en la JVM contra HTTPS y sube la APK como artefacto.
- El módulo de escritorio en Ubuntu, Windows y macOS 15 Intel (`macos-15-intel`): `go vet`, `go test` y `go build`; la variante de Windows añade `-H=windowsgui`. Se usa la etiqueta Intel porque `macos-15` apunta a runners arm64, cuya cola de capacidad puede cancelar los trabajos en espera a los 15 minutos.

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
│   ├── platform_windows.go          # consola GUI, instancia única, archivo con la URL del panel
│   ├── platform_other.go            # ganchos de plataforma sin efecto
│   ├── rsrc_windows_amd64.syso      # icono del .exe de Windows (generado con rsrc)
│   ├── internal/proxy/              # núcleo del proxy + pruebas Go
│   └── web/                         # HTML, CSS, JS, i18n, banderas, fuentes y favicon integrados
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
- **Endpoint PAC:** se sirve solo mientras el proxy está activo, en el mismo puerto del proxy; devuelve la dirección y el puerto del proxy a partir de la cabecera `Host` saneada de la petición y no contiene credenciales.
- **Consola de escritorio:** solo lectura y local. Muestra las URL y hosts visitados de las últimas 120 líneas en la memoria del panel, nunca escribe en disco y LIMPIAR la vacía. Trata la URL del panel con su token como privada.
- **Solo TCP:** HTTP y HTTPS (`CONNECT`). No hace UDP, SOCKS ni VPN.
- **HTTPS sin inspección:** `CONNECT` es un relé TCP ciego; TetherProxy no descifra el tráfico.
- **Hotspot:** el móvil debe tener datos activos y el portátil estar conectado al hotspot del móvil o a la misma red.
- **Batería:** algunos fabricantes pueden cortar el servicio Android si no das permiso de notificaciones y quitas la optimización de batería a la app.
- **Puerto:** si `8080` está ocupado, cámbialo en la app y en los ajustes de proxy del cliente.
- **Firma:** los binarios de la release no están firmados ni notarizados; la APK de Android usa una clave local de desarrollo.
- No está en Google Play; se instala como APK.

## Probado

- **Android 2.5.0, emulador API 35 (Android 15, x86_64), compilación final (`be028d95`, versionCode 12):** instalada encima de 2.4.2 conservando ajustes y la incorporación completada. El pie muestra 2.5.0; inicio/parada funcionan; HTTP y HTTPS por el proxy devuelven 200; 0 registros de servicio tras parar; 0 crashes. La APK 2.5.0 solo cambia respecto a 2.4.2 en la etiqueta de versión y las capturas de docs se tomaron de 2.5.0.
- **Android 2.4.2, emulador API 35 (Android 15, x86_64), compilación (`2d9c137f`, versionCode 11):** instalada encima de 2.4 conservando ajustes (idioma, puerto e incorporación completada). El cajón de apps muestra el nuevo icono adaptativo (esquinas crema y enlace naranja sobre `#12110F`); con el proxy activo la notificación muestra la misma silueta monocroma; con el proxy detenido y activo la pequeña raya bajo el valor del puerto ya no aparece y solo queda la línea fina de lado a lado entre PUERTO y BATERÍA; el campo del puerto sigue siendo editable, inicio/parada funcionan, HTTP y HTTPS por el proxy devuelven 200, el pie muestra 2.4.2 y 0 crashes. Los antiguos PNG azules siguen eliminados (desde Android 8 siempre se usa el icono adaptativo) y las capturas de docs se tomaron de 2.4.2.
- **Android 2.4, emulador API 35 (Android 15, x86_64), compilación `d350de0e` (versionCode 9):** instalada encima de 2.3 conservando ajustes (idioma, puerto y incorporación completada). Con datos nuevos y locale de app `fr-FR` guarda `lang=fr` y muestra el cartel inicial en francés; sin locale de app usa inglés; con `es-ES` arranca en español. Bienvenida + tutorial de 4 pasos completado en español: el paso final menciona `?` (Ayuda, resumen de sesión y batería) y GUÍA; Entendido guarda la incorporación y mantiene el proxy activo.
- **Ayuda y guía de configuración (compilación 2.4):** con el proxy detenido, Ayuda muestra la frase de sin sesión y Probar conexión pide activar antes el proxy. Con el proxy activo, la línea de sesión se actualiza en vivo desde 0; cuatro descargas del PAC la dejan en `CONEXIONES 0 · DATOS 0 B`, y dos peticiones por el proxy más la prueba de conexión terminan en `CONEXIONES 3 · DATOS 13 KB`; parar y arrancar el proxy reinicia los contadores a 0. Probar conexión informa de éxito a través de `127.0.0.1:8080`; la lista muestra estado del proxy, IP local, permiso de notificaciones y batería. Con las notificaciones revocadas la fila muestra No permitidas y Ajustes abre los ajustes de notificaciones de la app; Quitar abre la pantalla del sistema de batería sin restricciones y la fila se actualiza al volver. Volver a ver la guía cierra Ayuda y arranca el tutorial en el paso 1. GUÍA muestra `http://10.0.2.16:8080/proxy.pac`, COPIAR URL la copia, y los cinco idiomas muestran su propia frase de Ayuda, etiqueta de copiar URL y URL PAC (104 claves por idioma, sin claves ausentes). Compartir abre el selector de Android con la vista previa de la configuración. Con el puerto 18099 ocupado, Activar muestra el error y `Usar 18100`; un toque rellena 18100 y arranca el proxy.
- **Endpoint PAC (compilación Android 2.4):** `GET` y `HEAD /proxy.pac` con `Host: 10.0.2.16:8080` devuelven 200, `application/x-ns-proxy-autoconfig; charset=utf-8` y `PROXY 10.0.2.16:8080; DIRECT` con exclusiones `DIRECT` para nombres locales, loopback, rangos privados y la propia dirección. Una petición cruda con `Host: evil"); alert(1);//` devuelve el script con `PROXY 127.0.0.1:8080; DIRECT`, sin texto inyectado y sin comprobación de host duplicada. Las peticiones PAC no cuentan en el resumen de sesión.
- **Diseño y accesibilidad (compilación 2.4):** en 360x800 dp con navegación de 3 botones la pantalla principal no tiene ningún nodo desplazable con el botón `?` y la fila GUÍA / COMPARTIR presentes; las hojas de Ayuda y de la guía caben a letra normal sin desplazamiento interno. Con letra al 200 % ambas hojas se limitan a la altura de pantalla menos 96 dp, se desplazan por dentro y mantienen sus acciones accesibles. El cartel de bienvenida, las transiciones del tutorial y el flujo con escala de animación 0 se comprobaron en 2.3 con el mismo código de TutorialOverlay; el flujo de 4 pasos y el texto actualizado del paso 4 se repitieron en 2.4.
- **Funcionamiento y consumo Android (compilación 2.4):** HTTP y HTTPS por el proxy devuelven 200; HTTPS con la pantalla apagada devuelve 200; la conexión simultánea número 65 recibe `HTTP/1.1 503 Service Unavailable`; el wake lock `TetherProxy:traffic` se suelta al parar el tráfico y no se vuelve a coger en reposo; tras parar quedan 0 registros de servicio y 0 wake locks activos; 0 crashes. Límites conservados: 64 conexiones con 503, 12 s de gracia del wake lock por tráfico, túneles inactivos cerrados a los 10 minutos, sin polling y sin WifiLock de alto rendimiento.
- **Pruebas Go de escritorio:** `go vet ./...` y `go test ./...` pasan en los dos paquetes, incluyendo reenvío HTTP, eco `CONNECT`, límite de conexiones con reutilización de hueco, timeout de inactividad, rechazo de auto-bucle, peticiones mal formadas, ida y vuelta de configuración, autenticación por token, estados de error, conflictos de puerto comodín, señal de cierre, las pruebas PAC de 2.4 (servido en el puerto del proxy, saneado de cabecera Host, sin contar como túnel), la comprobación del recurso `/favicon.ico`, los eventos HTTP y CONNECT del proxy (método, estado, bytes, duración) y el registro de inicio, el error de puerto ocupado y el endpoint protegido para limpiar la consola.
- **Escritorio 2.5.0 portable en Windows x64 con Chrome:** un solo ejecutable, sin instalador, etiqueta de versión 2.5.0. El subsistema PE es GUI (2), así que no se crea ventana de consola; lanzado con salida redirigida, `-no-browser` sigue imprimiendo `UI_URL=...` y `-version` sigue mostrando `TetherProxy Desktop 2.5.0`. Un segundo lanzamiento imprime la misma URL del panel, termina al instante y deja exactamente un proceso en marcha. El ejecutable mantiene incrustado el icono de 2.4.2 (extraído del `.exe` compilado para verificarlo) y el panel sirve `/favicon.ico` con `image/x-icon`. La consola integrada muestra la línea de inicio, el proxy escuchando, dos líneas GET 200 con duración y bytes, las líneas CONNECT de apertura y cierre con totales, y el error de puerto ocupado; las etiquetas, los estados y el mensaje de vacío cambian entre inglés y español, LIMPIAR vacía el registro y se desactiva hasta que hay actividad nueva, y las líneas nuevas hacen scroll automático cuando la vista está abajo. A 1280x800 el panel a dos columnas más la consola cabe en 800 px sin scroll de página ni desbordamiento horizontal; a 390x844 y 320x568 no hay desbordamiento horizontal y la columna de mensaje parte línea. Inicio/parada, bloque exacto copiado al portapapeles, cambio de idioma en caliente, diálogo de idioma, PAC `GET`/`HEAD` y Cerrar app funcionan. Las capturas de docs se tomaron de 2.5.0 a 1280x800.
- **CI:** el flujo compila Android, prueba el núcleo del proxy en la JVM contra HTTPS y ejecuta Go vet/test/build en Ubuntu, Windows (con `-H=windowsgui`) y macOS 15 Intel; consulta la pestaña Actions para ver la última ejecución.
- **Sin probar:** móvil Android físico, Doze real ni fabricantes que restringen servicios en segundo plano; los binarios de escritorio para Linux y macOS se compilan de forma cruzada y en CI, pero no se ejecutaron en esos sistemas aquí; no se grabó un doble clic manual desde el Explorador (el subsistema GUI se verificó en la cabecera PE y lanzando el ejecutable con normalidad), la rama de fallo de Probar conexión (proxy activo sin salida a internet) no se forzó en el emulador y el fallback de Compartir al portapapeles no se activó porque había selector.

## Licencia

MIT © 2026 Jesús Sanz ([ElGsusete](https://github.com/ElGsusete))
