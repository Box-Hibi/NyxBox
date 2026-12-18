# Verificación de NyxBox 1.3.0

El APK de prueba corresponde a `io.github.boxhibi.nyxbox`, código 4, mínimo API 26 y destino API 36. Se compiló con JDK 21, SDK 37 y Gradle 9.7.1.

## Resultados

| Comprobación | Resultado |
| --- | --- |
| Paquete | Gradle compiló el APK y la instrumentación por separado. apksigner verificó la firma v2 y el certificado coincide con 1.2.0. El APK mide 6 869 285 bytes. Los recursos de la interfaz son HTML, CSS y dos archivos JavaScript. |
| Android | Se instaló la 1.3.0 sobre la 1.2.0 en un emulador Android API 37 x86_64. Se abrió la bienvenida con el gato, se entró en Inicio y se comprobó la opción de reintentar sin conexión. |
| Portadas | En Chromium, una respuesta de imagen de 96 px se sustituyó por la de 1200 px después de decodificarla y se reutilizó al mostrar el reproductor. Una segunda petición falló de forma intencionada y se conservó su miniatura. Se verificó que se conserva el elemento de imagen al actualizar las secciones. |
| Descargas | PlaybackCheck rechazó una respuesta 206 truncada, unió dos fragmentos de un WAV mediante un transporte simulado, comparó el contenido byte a byte y verificó el registro en la biblioteca y la reproducción local. La interfaz mostró avance y permitió reintentar un error simulado. |
| Catálogo | El lector reconoció pistas y vídeos sin duplicados en un caso controlado. También reconoció álbumes, listas y artistas de una muestra recortada de la respuesta pública de listas de éxitos de julio de 2026 del proyecto [ytmusicapi](https://github.com/sigma67/ytmusicapi). |
| Cola | Se retiró una entrada heredada, se desplazó la pista seleccionada a otro índice y se comprobó que mantuvo su identificador. La interfaz envió el nuevo índice al arrastrar por el asa. |
| Vídeo | Con una grabación local de pantalla sin audio y un WAV de prueba por separado, Media3 produjo el primer fotograma y seleccionó las dos pistas. Al volver a audio se conservó el identificador de la canción. |
| Recuperación | Se simuló una fuente inexistente seguida de un WAV válido. Se comprobó la recuperación desde 2,4 segundos, la cancelación durante una pausa y el cambio a la siguiente pista. |
| Interfaz | Playwright verificó el arrastre de la píldora, los tres gatos animados, perfiles con enlaces a álbumes, detección de carga, seis formas de botón, seis barras de progreso, Inicio, cambio Canción / Vídeo, seis estilos, letras, cola, listas, búsqueda, favoritos, ecualizador, copias, CSV y persistencia. Se comprobó el encaje del reproductor en 360 × 740, 412 × 900 y 844 × 390. |

## Límites de las pruebas

El emulador devolvió `UnknownHostException` al consultar Inicio y las listas de éxitos. No se pudo resolver la dirección del servicio. Las comprobaciones con datos de prueba y archivos locales dejan pendientes las recomendaciones en vivo, la búsqueda remota, el tiempo hasta escuchar la primera nota, los videoclips por internet, la precarga, las descargas reales por internet y las letras en línea. La prueba de vídeo utiliza una superficie de Android y verifica los formatos activos. No evalúa la sincronización perceptible de un videoclip real.

El emulador sin salida de sonido llegó a mostrar un aviso de que la interfaz del sistema no respondía durante la primera apertura. Tras esperar, se pudo entrar en NyxBox. La revisión final coloca el vector animado antes de crear la WebView. En una apertura en frío se observó el gato en el primer fotograma capturado. La carga del equipo impide usar este ensayo para estimar la fluidez o el tiempo de arranque en un teléfono. Quedan por comprobar la calidad audible, los efectos, las rutas Bluetooth, el widget en un lanzador real, las versiones antiguas de Android y el rendimiento en un teléfono físico.

## Repetir las pruebas

Para las pruebas de interfaz se requiere Node.js 20 o posterior. Desde la raíz del repositorio ejecuta lo siguiente.

```sh
npm install --no-save --no-package-lock playwright
npx playwright install chromium
node tests/interface.cjs
```

La prueba sirve únicamente los recursos del paquete en el navegador, sustituye el canal Android por un registro de mensajes y emplea datos locales. No requiere credenciales de servicios musicales.

Para la prueba del APK en un emulador limpio, compila y ejecuta los siguientes comandos con Android Platform Tools en el PATH.

```sh
./gradlew :app:assembleDebug
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
adb shell am start -W -n io.github.boxhibi.nyxbox/.MainActivity
```

Reproduce una sesión, pulsa Inicio en Android y revisa `adb shell dumpsys media_session`. Comprueba que la posición aumenta y que la sesión acepta `KEYCODE_MEDIA_NEXT` y `KEYCODE_MEDIA_PAUSE`. Vuelve a NyxBox y añade un archivo de prueba desde el selector.

### Comprobar la recuperación del audio

Utiliza un emulador de pruebas con una cola vacía. El código de verificación se compila en un APK de instrumentación independiente y deja la cola vacía al terminar con éxito. No requiere acceso a un catálogo. En el registro de ExoPlayer se esperan errores de archivo inexistente durante la simulación.

```sh
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w io.github.boxhibi.nyxbox.test/io.github.boxhibi.nyxbox.PlaybackCheck
```

Resultado observado en el emulador

```text
OK: feed, offline download, truncation, migration, reorder, recovery, position, pause and skip, chart, video + audio
```

Las dos últimas comprobaciones son opcionales. Se activan cuando la caché privada de la aplicación contiene `test-chart.json` con una respuesta de listas que incluya álbumes, listas y artistas, o `test-video.mp4` con una pista de vídeo sin audio. Los archivos de prueba no se distribuyen en el APK.

Para comprobar la conectividad con el proveedor desde el emulador, ejecuta el siguiente comando. El diagnóstico muestra los tiempos y el número de secciones o la clase de error. No requiere una cuenta.

```sh
adb shell am instrument -w -e live true io.github.boxhibi.nyxbox.test/io.github.boxhibi.nyxbox.PlaybackCheck
```

## Entorno y firma

En el entorno de desarrollo original se usó la caché local de dependencias por la restricción de red. Una restricción de acceso de Windows al cerrar JAR y bloquear el almacén de depuración exigió una configuración local temporal de compilación de Java y una firma de prueba generada fuera del repositorio. Se mantuvo la comprobación de errores de javac y se verificó el APK firmado con apksigner. La compilación estándar desde una caché vacía queda por comprobar.

SHA-256 del APK probado

```text
4657e4fc7cd9194e7808a129e7e15eb300a682b272ddc0955715cfd0e1e48f42
```
