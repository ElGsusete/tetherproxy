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

### Uso desde el portátil (misma Wi-Fi o hotspot)

**Opción A — misma red Wi-Fi (recomendada: sin hotspot, menos batería y calor).** Conecta móvil y portátil a la misma Wi-Fi de confianza. El router debe permitir la comunicación entre dispositivos (sin aislamiento de clientes).

**Opción B — hotspot del móvil.** Activa los datos móviles y el hotspot, y conecta el portátil a él.

Después:

1. En TetherProxy pulsa **Activar proxy**. Acepta las notificaciones para ver el aviso permanente.
2. Pulsa **Quitar ahorro de batería** y permite que la app se ejecute siempre en segundo plano. Así Android no corta el proxy con la pantalla bloqueada.
3. Copia el bloque que aparece en **EN EL PORTÁTIL**. Ejemplo típico:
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

Toca la pastilla con la bandera arriba a la derecha. El idioma elegido se guarda y también actualiza la notificación activa.

<img src="docs/language-picker.png" width="280" alt="Selector de idioma">

### Batería y calor (v1.3)

Pensado para sesiones largas con la pantalla bloqueada:

- **Wake lock por tráfico real**: la CPU duerme mientras no circulan bytes, aunque queden conexiones HTTPS/WebSocket abiertas sin actividad. El wake lock parcial se coge cuando hay datos y se suelta 12 segundos después del último byte; se vuelve a coger en cuanto llegan datos nuevos.
- **Túneles idle cerrados**: las conexiones sin datos durante 10 minutos se cierran para liberar sockets e hilos.
- **Límite de recursos**: como máximo 64 conexiones de cliente simultáneas; las demás reciben `503 Service Unavailable` y se cierran.
- **Sin WifiLock de alto rendimiento**: no se fuerza la radio Wi-Fi a máxima potencia.
- **Sin polling**: los cambios de IP/red se gestionan con callbacks de `ConnectivityManager`, sin temporizadores periódicos.
- **Sin logs por petición** en release; la notificación solo se actualiza cuando algo cambia.
- Usar la **misma red Wi-Fi** evita por completo el consumo del punto de acceso hotspot. Lo que queda es el consumo normal de Wi-Fi/datos en reposo más el tráfico; el proceso del proxy está prácticamente inactivo.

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
- Consumo (v1.3, emulador API 35): sin wake lock `TetherProxy:traffic` en reposo; con un túnel abierto sin datos el wake lock se coge al inicio, se libera a los 12 s aunque el túnel siga abierto y se vuelve a coger al llegar datos nuevos (comprobado con eco de ida y vuelta); se libera 12 s después del último tráfico; HTTP/HTTPS funcionando con la pantalla apagada y 0 locks en reposo; al parar el servicio desaparecen notificación y locks; apagar/encender Wi-Fi actualiza la IP sin reiniciar el servicio.
- Límites e idle: la conexión 65 recibe `503 Service Unavailable`; al liberar un hueco entra la siguiente; los túneles idle se cierran por timeout (validado con un timeout corto en la JVM de escritorio).
- Núcleo del proxy en JVM de escritorio: HTTP, HTTPS, POST, concurrencia, límite de conexiones y parada limpia.
- No probado en un móvil físico, Doze real ni con operadores que restrinjan el hotspot.

## Licencia

MIT © 2026 Jesús Sanz ([ElGsusete](https://github.com/ElGsusete))
