# Verificación de NyxBox 1.7.0

Código de versión 8, mínimo API 26 y destino 36. [Resultados y artefactos](https://github.com/Box-Hibi/NyxBox/actions/runs/50431495614).

| Prueba | Alcance |
| --- | --- |
| Interfaz | Playwright con Chromium y puente Android simulado. Álbum, menú por canción, orden normal y aleatorio, cola, arrastre, salto, favorito, posición y estilos. Se midió la visibilidad de los controles a 320 × 568, 390 × 844 y 844 × 390. |
| Carátulas | Se verificó la imagen tras varios cambios de pista rápidos con la interfaz suspendida, la del minirreproductor y el uso de una imagen local de 1200 píxeles. La ilustración de las capturas solo existe en las pruebas. |
| Red | NetworkCheck simula una posición detenida en 2 s, pausa voluntaria, crecimiento del búfer, calidad y límites de precarga. Playwright comprueba la pérdida de red y la recuperación de la carga. |
| APK | Compilación de la variante de prueba y comprobación de firma con apksigner. |

| Android 15 | En el emulador se instaló la APK, se abrió Ajustes y se volvió a la misma tarea y proceso. PlaybackCheck comprobó MediaSession, descarga, JPEG de 1200 px, archivo truncado, migración, orden, recuperación, posición, pausa y salto. El intento sin actividad visible falló al iniciar la descarga ya guardada. La prueba pasó al iniciarla desde primer plano. No se comprobó el inicio en frío de audio en segundo plano. |

## Verificación en un teléfono

1. Con la pantalla de Ondas abierta, pasar a otra aplicación. Volver una vez sin cambiar de canción y otra después de saltar dos pistas desde la notificación. Comparar portada, título, progreso y minirreproductor. Repetir en Vinilo y vídeo.
2. Probar con movimiento reducido. El relevo del primer fotograma debe ser inmediato. Si el sistema ha cerrado el proceso, se usará la pantalla de inicio habitual. Una prueba de cambio de actividad no mide todos los fotogramas de la pantalla física.
3. Comparar Automática con Máxima y Ahorro usando datos móviles. Interrumpir la conexión tras empezar y recuperarla. Comprobar que se conserva la posición y se respeta una pausa voluntaria. La detección espera unos 13 s sin avance tras el inicio o 22 s si aún no empezó. Se comprueba por intervalos de 2 s.
4. Descargar una pista con portada y dejar que se guarde la imagen. Cerrar, desconectar y volver a abrir. Verificar la portada en Biblioteca, cola y reproductor. Si la fuente no entregó una imagen válida, reabrir la canción con conexión para reintentar.

## Historial de la 1.6.0

APK de prueba de 168 189 455 bytes. Identificador `io.github.boxhibi.nyxbox`, versión 7. Se compiló con Gradle y se instaló sobre la 1.5.0 en un emulador con la ABI arm64-v8a seleccionada.

| Prueba | Alcance observado |
| --- | --- |
| Reproductor | Un MediaController se conectó por SessionToken. Se comprobaron pausa, desplazamiento y reanudación. Pasaron los casos de recuperación, orden, salto, descarga local, archivo truncado, migración, vídeo junto a audio, PCM, carátula, color, títulos y widget de letras. |
| Motores locales | En una compilación de desarrollo de la 1.6, Cactus devolvió next_song para «pasa a la siguiente canción». Kokoro generó 186 044 bytes WAV para el saludo. El modo dj imprime resultados incluso si ocurre un error. Hay que leer la salida. |
| Interfaz | Playwright en tres tamaños con puente Android simulado. Se ejercitaron la recomendación, las playlists JSON y la aplicación de temas. |
| Pendiente | Prueba física en gama baja, asistentes externos reales, envío a un chat, OAuth, Rich Presence y aviso de GitHub a Discord. La síntesis por separado no comprueba el saludo completo con transición a la canción en un teléfono real. |

Ejecuta `node tests/interface.cjs` con Playwright y Chromium instalados. Para instrumentación utiliza un emulador desechable porque la prueba modifica la cola y los datos de la app.

```sh
./gradlew :app:installDebug :app:installDebugAndroidTest
adb shell am instrument -w io.github.boxhibi.nyxbox.test/io.github.boxhibi.nyxbox.PlaybackCheck
adb shell am instrument -w -e dj true io.github.boxhibi.nyxbox.test/io.github.boxhibi.nyxbox.PlaybackCheck
```

## Historial de pruebas de la 1.5.0

El APK de prueba corresponde a `io.github.boxhibi.nyxbox`, código 6, mínimo API 26 y destino API 36. Se compiló con JDK 21, SDK 37 y Gradle 9.7.1.

## Resultados

| Comprobación | Resultado |
| --- | --- |
| Paquete | Se verificó el APK de 6 725 606 bytes con apksigner. El certificado coincide con 1.4.0. |
| Instalación | Se instaló la compilación de prueba sobre 1.4.0 en un emulador API 37 x86_64. Se reinstaló la compilación final y se verificaron el arranque en frío, la bienvenida y el regreso desde Inicio de Android con el mismo proceso. |
| Reproducción | La prueba con archivos locales comprobó vídeo y audio simultáneos, identidad de la pista y posición al volver a audio, captura de muestras PCM, decodificación de portada y cálculo del color. |
| Datos | Pasaron los casos de catálogo controlado, limpieza de título, descarga local, detección de archivo truncado, migración, cola, recuperación, posición, pausa y salto. |
| Interfaz | Playwright comprobó tres tamaños, selección de vídeo alternativo, solicitud de archivo, carrusel, letra traducida y ocultación, pausa del espectro, arrastre del ecualizador y color desde la portada, además de los casos anteriores. |

| Interfaz 1.5 | Se verificó que el contenedor y los controles de transporte permanecen al saltar de pista. Se comprobó la importación simulada por enlace, nombre, avatar, portada, gato sobre mosaico, campana, envío del comando flotante, estado suspendido y el recorte al 50 % de una palabra con LRC avanzado. |
| Android 1.5 | Android registró los dos widgets. La instrumentación creó la vista nativa del segundo y verificó la lectura de marcas LRC. La primera compilación falló al reanudar antes de crear WebView. La APK final incluye la corrección. |

## Límites de las pruebas

No se probó de extremo a extremo la burbuja sobre otras aplicaciones, la selección de fotos en una galería real, una importación por red ni la fluidez en un equipo físico de gama baja.

Las pruebas usaron material local y respuestas controladas. No se confirmó la reproducción en línea, las descargas de proveedores reales, la disponibilidad de letras o de servicios de traducción ni las búsquedas externas. La prueba del widget comprobó portada y color en memoria. Falta comprobar su apariencia en un lanzador físico y la de la notificación en cada versión de Android. La prueba de interfaz comprueba la solicitud al selector de vídeos del teléfono. El clip local de la instrumentación se inyectó directamente en el reproductor.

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
OK: feed, offline download, truncation, migration, reorder, recovery, position, pause and skip, chart, video + audio, PCM, cover + tint, title, lyrics widget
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
5c2d44852899f01aacc518cd3a20bb9e4c8901add75e5a84e0cee05f64461775
```
