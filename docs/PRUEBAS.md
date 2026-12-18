# Verificación de NyxBox 1.1.0

La versión de prueba corresponde al identificador `io.github.boxhibi.nyxbox`, código 2, mínimo API 26, destino API 36. Se compiló con JDK 21, SDK 37, Gradle 9.7.1 y Android Gradle Plugin 9.5.3.

## Resultados

| Comprobación | Resultado |
| --- | --- |
| APK | Gradle completó assembleDebug y apksigner verificó la firma v2 de prueba. |
| Instalación y actualización | Se abrió la nueva interfaz en Android API 37 x86_64 tras instalar una compilación de la 1.1.0 sobre la 1.0.0 y se conservó el perfil. También se comprobó un inicio limpio con la compilación final. |
| Reproducción | La sesión multimedia pasó a PLAYING con Órbita violeta, avanzó más de veinte segundos y cambió a Marea baja. Se verificó el avance en segundo plano y la pausa mediante KEYCODE_MEDIA_PAUSE. |
| Error y recuperación | PlaybackCheck alimentó el reproductor real con una ruta local inexistente seguida de un WAV válido. Se recuperó la reproducción en la posición solicitada. Dos pruebas adicionales confirmaron que pausar o saltar de pista durante la espera cancela la recuperación anterior. |
| Interfaz | Se probaron el perfil y su avatar, cuatro estilos, movimiento reducido, navegación, favoritos, listas, CSV, cola, letras LRC, ecualización, copia y persistencia. Se midió el reproductor en 360 × 740, 412 × 900 y 844 × 390. |
| Buscar | Con respuestas simuladas se comprobó la caché, la omisión de resultados obsoletos, la conservación de coincidencias locales ante errores y la ausencia de nombres de servicios en los estados normales. |
| Internet | La búsqueda de Aurora en el emulador agotó la espera. No se confirmó la latencia de un inicio remoto, el acceso a transmisiones en vivo, la precarga por red, el vídeo, las letras remotas ni las descargas. |

La comprobación de reproducción se basó en el estado de Media3 y de la sesión de Android. El emulador se ejecutó sin salida de sonido. Queda por comprobar la calidad audible, los efectos, el widget en un lanzador real, las rutas Bluetooth, la compatibilidad con versiones antiguas y el rendimiento en teléfonos físicos.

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
OK: recovery, position, pause and skip
```

## Entorno y firma

En el entorno de desarrollo original se usó la caché local de dependencias por la restricción de red. Una restricción de acceso de Windows al cerrar JAR y bloquear el almacén de depuración exigió una configuración local temporal de compilación de Java y una firma de prueba generada fuera del repositorio. Se mantuvo la comprobación de errores de javac y se verificó el APK firmado con apksigner. La compilación estándar desde una caché vacía queda por comprobar.

SHA-256 del APK probado

```text
760fa5df0a83a52bff06478719e457d1862a9ddc4cf71764ce3fafe504728ac9
```
