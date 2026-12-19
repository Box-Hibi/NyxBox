# Verificación de NyxBox 1.9.1 · Radio Hibi

[Compilación y resultados](https://github.com/Box-Hibi/NyxBox/actions/runs/50522019641) · [Código de los instaladores](https://github.com/Box-Hibi/NyxBox/commit/ce70aa6ffb8add094ed8dede2a7176c3ebf20774)

La edición de prueba tiene código de versión 12. Para probarla sin retirar Pulso 1.9.0, elige **NyxBox Radio**. Esta variante se instala con su propia biblioteca. El identificador de Pulso es el de la prueba anterior, pero las dos firmas de depuración son distintas. Android requiere la firma original para instalar una actualización directa.

- [NyxBox-Radio-1.9.1.apk](https://github.com/Box-Hibi/NyxBox/actions/runs/50522019641/artifacts/17323696294) con SHA-256 `4c2bd8681ff6438db225613d7a661c7d1b076e50ca1b76a9ac380aea5b951f55`
- [NyxBox-1.9.1-prueba.apk](https://github.com/Box-Hibi/NyxBox/actions/runs/50522019641/artifacts/17323069380) con SHA-256 `f679091c767a1c6bc067dbe18e16b893b17bee418c129727268868b4f3fb3445`

Los archivos de Actions requieren iniciar sesión en GitHub y tienen una retención limitada. La copia JSON de Pulso se puede importar en Radio desde **Perfil → Datos y almacenamiento**. Conserva la aplicación anterior para mantener su historial y sus descargas.

| Entorno | Comprobación |
| --- | --- |
| Navegador con el puente Android simulado | Inicio, apertura directa, portada persistente, escritura y envío de pedidos, respuesta de dictado simulada, pausa, salto, repetición, cambio de mezcla, cola, solicitud de guardado, idioma y minimización. Capturas verticales de 400 × 840 y 320 × 568 y horizontal de 720 × 390. |
| Letras | La actualización de portada mantiene el mismo panel. Se comprobaron marcas por palabra, línea sin marcas inventadas, desplazamiento del archivo, traducción y conversión de una muestra TTML. |
| Banco de voz | Se generaron 32 locuciones por idioma y dos tonos. El emulador abrió una muestra de cada categoría en los dos idiomas. |
| Android 15 | Compilación Pulso en emulador. Se verificó la mezcla de la voz y la recuperación del volumen, el avance en la emisora, MediaSession, descargas de prueba y recuperación del reproductor. La variante paralela se compiló con el mismo código y se comprobó su firma y su identificador. |
| Dictado | Se comprobó la instalación del paquete español, la carga de Vosk y el procesamiento de un bloque de silencio en el emulador. |

La percepción de la voz, la precisión del micrófono en un entorno real y los tiempos de red dependen del teléfono. Las pruebas de letras utilizan datos controlados. El catálogo de cada proveedor varía y algunas canciones solo tienen texto o carecen de letra. La interfaz en inglés incluye las pantallas principales y conserva algunos textos en español.

---

# Verificación de NyxBox 1.9.0 · Pulso

[Pruebas y archivos de GitHub Actions](https://github.com/Box-Hibi/NyxBox/actions/runs/50516995126) del [código del instalador](https://github.com/Box-Hibi/NyxBox/commit/2617c87f58711a19692e5187923def16d57faeed). Código de versión 11. La APK de prueba usa `io.github.boxhibi.nyxbox.preview.pulso` para convivir con las ediciones anteriores sin sustituir sus datos.

| Prueba | Resultado y límites |
| --- | --- |
| HibiCheck | Órdenes en español, artista sin verbo, «Pon algo de Bad Bunny», «Bad Boni», negaciones y mezclas para entrenar o relajarse. Se comprobaron las frases que recibe Kokoro y la separación de las peticiones literales. |
| Playwright | Al abrir el panel no se inició música. Se comprobó la portada Pulso, el indicador de emisión, el interruptor de comentarios, el cambio de voz y la exclusión de una reproducción reciente con alternativas. Se probaron los tres botones de Biblioteca y se simularon el progreso y la revisión de playlists de ambos servicios. |
| Android 15 | Se sintetizó una presentación con Pulso, Dora y Alex. Se verificaron el descenso del volumen mientras hablaba Hibi, la recuperación al pausar a través de MediaSession, el comentario en el cambio automático y la salida de radio sin detener la canción. Se usaron pistas de prueba y una caché de voz preparada en el emulador. |
| Playlists | Se verificaron el formato de enlaces, los créditos, la exclusión de otro artista y el orden. En el emulador se procesaron las páginas públicas de Spotify Top 50 Ecuador (50 entradas) y Apple Music Top 100 Ecuador (100 entradas). Se encontró una coincidencia por título y artista en una consulta en vivo para el primer tema de prueba. El conteo de entradas no equivale a importar ni escuchar todas las canciones. |
| Reproductor | Firma de APK, MediaSession, recuperación después de un error de red, posición, saltos y descargas de prueba. |

La muestra de voz se generó con datos de ejemplo. El emulador funciona sin salida de audio. La sensación de naturalidad, el dictado con micrófono real, el consumo con pantalla apagada y el comportamiento con Bluetooth en móviles de gama baja requieren pruebas en el dispositivo. La app puede omitir una locución tardía en lugar de retener la música. Las vistas públicas de playlists no garantizan acceso a todas las pistas.

SHA-256 de `NyxBox-1.9.0-prueba.apk` — `5392b988a6add60bbd83eff13202561b4b894ee24edc2a14f1dc129a559b9b79`.

---

# Verificación de NyxBox 1.8.1

Código de versión 10. [Compilación y pruebas en GitHub Actions](https://github.com/Box-Hibi/NyxBox/actions/runs/50458674429) del [código del instalador](https://github.com/Box-Hibi/NyxBox/commit/aff2a89380503385187f45e6db9fe7a98c2d4199). La edición **NyxBox Hibi** usa `io.github.boxhibi.nyxbox.preview.hibi` y la autoridad de archivos `io.github.boxhibi.nyxbox.preview.hibi.share`. La edición 1.8.0 utiliza `io.github.boxhibi.nyxbox.preview` y su propio proveedor de archivos. El cambio de identificador separa las dos bibliotecas y permite conservar la app anterior aunque las firmas de los ejecutores sean diferentes.

| Prueba | Resultado y alcance |
| --- | --- |
| Locución | HibiCheck comprobó frases de presentación, pronunciación, omisión de créditos problemáticos y reconocimiento de órdenes a partir de texto. |
| Interfaz | Playwright y un puente Android simulado comprobaron las preferencias de timbre y estilo, la muestra de voz, la activación de comentarios, el contexto de favoritos e historial y el dictado simulado. |
| Android 15 | Se verificó la firma y se ejecutó PlaybackCheck en el emulador. Las dos voces de Kokoro generaron archivos WAV distintos para la misma frase. También se comprobaron MediaSession, el manejo de la cola, reproducción, pausa, salto, descargas y recuperación. |
| Importación | Se usó la función de exportación de la APK 1.8.0 y la función de importación de la 1.8.1 en Node.js con datos de prueba. Se comprobó que una favorita importada influye en la sugerencia de Hibi. El historial, las descargas y los ajustes de voz quedan fuera de la copia antigua. Se verificó que la 1.8.1 guarda y recupera timbre, estilo y comentarios. |
| Escucha de ejemplo | Se sintetizaron dos frases con cada voz en ONNX Runtime de escritorio y se compararon los archivos del modelo y los timbres con los del instalador. Los ejemplos usan datos ilustrativos. |

Queda por comprobar el tiempo de espera antes de hablar en móviles de gama baja, la mezcla de voz y música con auriculares Bluetooth y la captación del micrófono en un teléfono real. El emulador se ejecutó sin salida de audio. La comprobación de los archivos de voz no evalúa su naturalidad ni garantiza la pronunciación de todos los nombres.

SHA-256 de `NyxBox-1.8.1-prueba.apk` — `3d4a36beb96e69579f4b9eacffebe3f3b402162314ee9c71c45a3024d58780e6`.

---

# Verificación de NyxBox 1.8.0

Código de versión 9, mínimo API 26 y destino 36. [Compilación y pruebas](https://github.com/Box-Hibi/NyxBox/actions/runs/50455408581) del [código de la APK](https://github.com/Box-Hibi/NyxBox/commit/1efeb0cec0b604cea59a2abe7b4d133e9f01e355). El instalador de prueba se identifica como `io.github.boxhibi.nyxbox.preview` y se firma con la clave de depuración del ejecutor.

| Prueba | Resultado y alcance |
| --- | --- |
| HibiCheck | Pasaron los ejemplos de órdenes, negación, acentos, selección y diversidad de locución. |
| Interfaz | Chromium con Playwright y puente Android simulado. Pasaron los cambios de aspecto, prueba de voz, dictado simulado, descarte de un resultado tardío, búsqueda de clip editada, búsqueda pendiente al abrir artista y eliminación de una sola repetición. Se verificaron los controles del reproductor en tres tamaños. |
| Android 15 | La APK compiló y pasó la verificación de firma. El emulador comprobó la selección entre canciones, el cambio de calidad entre lectores, MediaSession, descarga, reproducción, recuperación y cola. |
| Voz | En una prueba local separada se extrajeron de la APK los pesos, el vocabulario y Dora. ONNX Runtime de escritorio produjo 4,65 s, 3,88 s y 3,15 s de audio para sendos ejemplos de Natural, Suave y Enérgica. Esta medición corresponde a la duración de los audios. |
| Portada al volver a descargar | Se repitió la secuencia de guardar, borrar y guardar con almacenamiento temporal y una descarga simulada. La segunda operación volvió a guardar la imagen. |

Para comprobarlo en el teléfono, mantén una cola con varias canciones y toca el micrófono. Rechaza primero el permiso y comprueba que puedas escribir. Habilítalo, pide una canción local y otra en línea. Prueba salir durante el dictado, cancelar una búsqueda y pausar desde la notificación durante la locución. Verifica que se recupera el volumen y que una respuesta tardía no cambia la música. Quedan pendientes la captura con micrófono físico, la fidelidad del reconocimiento de nombres según el idioma instalado y el rendimiento en datos móviles reales.

---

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
