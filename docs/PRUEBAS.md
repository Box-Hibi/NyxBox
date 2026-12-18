# Verificación de NyxBox 1.0.0

La versión de prueba corresponde al identificador `io.github.boxhibi.nyxbox`, código 1, mínimo API 26, destino API 36. Se compiló con JDK 21, SDK 37, Gradle 9.7.1 y Android Gradle Plugin 9.5.3.

## Resultados

| Comprobación | Resultado |
| --- | --- |
| APK | Gradle completó assembleDebug y apksigner verificó la firma v2 de prueba. |
| Instalación y arranque | Se instaló en un emulador x86_64 con Android API 37. Se comprobó un inicio limpio y una actualización con la misma firma. |
| Reproducción integrada | El sistema registró el estado PLAYING, el avance de la posición y la transición entre Órbita violeta y Marea baja. Se generaron tres archivos WAV. La primera pista tiene muestras de audio no nulas a 22 050 Hz. |
| Archivo elegido | Se importó un WAV de 40 segundos a través del selector del sistema y se confirmó su reproducción desde Biblioteca → Locales. |
| Segundo plano | Al salir a la pantalla de inicio siguió avanzando la posición. Los eventos multimedia de Android permitieron cambiar de canción y pausar. |
| Interfaz | Pruebas en Chromium de bienvenida, navegación, búsquedas con datos de prueba, favoritos, listas, CSV, cola, letra LRC, ecualización, copia, persistencia y dimensiones del reproductor en 360 × 740, 412 × 900 y 844 × 390. |
| Red | Una consulta real de YouTube Music agotó el tiempo de espera. Se confirmó el mensaje de error y la opción de reintentar. No se validaron resultados en línea, vídeo, letras remotas ni descargas reales. |

La comprobación de reproducción se basó en los datos del archivo y el estado de Android. El emulador se ejecutó sin salida de sonido. Queda por comprobar la calidad audible, los efectos, el widget en un lanzador real, las rutas Bluetooth, la compatibilidad con versiones antiguas y el rendimiento en teléfonos físicos.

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

En el entorno de desarrollo original se usó la caché local de dependencias por la restricción de red. Una restricción de acceso de Windows al cerrar JAR y bloquear el almacén de depuración exigió una configuración local temporal de compilación de Java y una firma de prueba generada fuera del repositorio. Se mantuvo la comprobación de errores de javac y se verificó el APK firmado con apksigner. La compilación estándar desde una caché vacía queda por comprobar.

SHA-256 del APK probado

```text
2e4d75bdbd4b4bcbbadb58e0282da52cb5d2d7f795b2bbe6549c43b541532747
```
