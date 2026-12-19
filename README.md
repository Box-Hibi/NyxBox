# NyxBox 1.9.1 · Radio Hibi

Reproductor para Android con interfaz en español y traducción parcial al inglés, biblioteca local y recomendaciones públicas de YouTube Music para Ecuador. NyxBox guarda el perfil, las listas y los ajustes en el dispositivo. La aplicación se inicia sin canciones de muestra ni carátulas inventadas.

[Mapa de pantallas y comparación con Mochy](docs/EXPERIENCIA.md) · [Pruebas y limitaciones](docs/PRUEBAS.md) · [Licencia](LICENSE)

## DJ Hibi · Pulso

En **Inicio → Prueba DJ Hibi → Escuchar**, la emisora elige la primera pista y abre un reproductor con el gato Pulso dentro de las ondas. También puedes entrar desde el gato del reproductor normal. Usa la flecha para minimizar y la × para terminar la programación de Hibi. La pista actual sigue sonando. El botón de mezcla genera otra selección. El micrófono y el campo de texto permiten pedir una canción durante la emisión.

- **Radio** prepara cuatro pistas por adelantado en la cola. Reduce el peso de las últimas 16 canciones y separa artistas cuando hay alternativas. Un pedido de artista puede agrupar hasta cuatro de sus canciones. La lista de sugerencias se nutre de las pistas disponibles, las favoritas y el historial. Si quedan pocas opciones, se pueden buscar pistas relacionadas con la que suena. La sesión termina si no hay más canciones disponibles o al elegir otra cola.
- **Peticiones** reconoce nombres sueltos, órdenes de transporte y algunos ambientes, entre ellos «Para entrenar», «Algo tranquilo» y «Para estudiar». Los ambientes consultan playlists del catálogo en línea. Si la búsqueda no da resultados, la radio informa del problema. No hay una conversación generativa abierta.
- **Locución** usa 64 grabaciones incluidas en la APK, 32 por idioma. Hay seis saludos, cinco respuestas a pedidos, 16 presentaciones y cinco comentarios por idioma. Se recuerda la posición en cada grupo. En español, en el primer tema de cada grupo de tres, Hibi intenta preparar una presentación personalizada del siguiente tema si queda tiempo. Se omite la síntesis anticipada en equipos con poca RAM o con calidad de audio baja. Si la frase aún no está lista, entra una locución del banco. La música en línea sigue dependiendo de la conexión.
- **Mezcla** atenúa el final de la canción durante los últimos 1,4 segundos cuando hay otra pista programada. Hibi baja el volumen de la pista durante cada locución y lo recupera después. Las canciones suenan consecutivamente, sin superponer dos pistas musicales ni sincronizar sus pulsos. Los comentarios de mitad de canción se pueden desactivar en Perfil. Solo se programan en un tema de cada tres si dura al menos 105 segundos.
- **Perfil → Idiomas** permite elegir español o inglés para Hibi y los comandos de voz. El idioma de la interfaz se puede cambiar por separado. La versión inglesa cubre la navegación principal y el reproductor de radio. Parte de los ajustes y los mensajes de Android siguen en español.
- **Perfil → DJ Hibi → Descargar dictado local** instala el modelo pequeño de Vosk para el idioma seleccionado. Se valida el archivo antes de descomprimirlo en el almacenamiento privado. Vosk usa los tonos suaves incluidos en la aplicación. Con el reconocimiento de Android los sonidos dependen del teléfono. Solo se escucha al pulsar el micrófono. Cerrar, minimizar o pasar a otra aplicación detiene la escucha. La radio sigue en el servicio de reproducción. Las búsquedas en línea envían el texto del pedido al proveedor de música.

## Letras

El reproductor consulta fuentes en paralelo y acepta la primera letra con marcas de tiempo que cumpla los requisitos de la fuente. Cuando conoce la duración, LRCLIB descarta la sincronización de una versión que difiera más de cuatro segundos. Unison permite convertir TTML compatible a LRC con marcas de palabra. Si solo hay texto, el usuario puede leerlo sin sincronización o importar LRC. Las letras ya guardadas se conservan. El botón de recarga permite buscar otra versión.

En **Letra → Aa**, adelanta o atrasa la letra en pasos de 0,1 segundos. Toca la cifra central para volver a cero. El ajuste es por canción. Al ocultar la cabecera, el área de texto mantiene su tamaño.

## Historial · DJ Hibi en la 1.8.1

Abre **Perfil → DJ Hibi**. Puedes comparar **Dora** y **Alex** con **Probar voz**, sin cambiar de canción. El timbre es independiente de los estilos **Natural**, **Suave** y **Enérgica**. Ambos usan Kokoro-82M y se incluyen en la aplicación. El archivo de la segunda voz añade unos 522 kB antes de comprimir.

Hibi puede mencionar una canción de tus favoritos, relacionarla con otro tema que escuchaste del mismo artista o recuperar una canción que lleva tiempo sin sonar. Se usa el historial, las estadísticas disponibles y los créditos de las canciones. Las presentaciones combinan frases escritas para Hibi con esos datos. Si un título es demasiado largo o tiene caracteres difíciles de pronunciar, Hibi puede omitirlo. El saludo personal se reserva para el inicio. El volumen baja gradualmente mientras Hibi habla y se recupera al terminar.

En **Comentarios** puedes elegir cuánto quieres oír.

- **Radio** es el modo inicial. Al pedir una recomendación o una canción, puede presentarla. Durante la reproducción puede comentar cada tres avances automáticos de la cola existente. Los saltos manuales no cuentan. Las intervenciones se suspenden al salir de la app y se omiten si llegan tarde, si estás viendo un vídeo o si tienes abierta otra hoja de opciones.
- **A pedido** permite escuchar la presentación de una recomendación. Las búsquedas por título inician la música directamente.
- **Sin voz** desactiva los comentarios y conserva las órdenes de voz, la escritura y la prueba de timbre.

La selección de voz, estilo, portada integrada y comentarios se incluye en las copias de preferencias. Las dos voces son propias de la distribución de Kokoro. La función no necesita una cuenta de Spotify.

## DJ Hibi y reproducción en la 1.8.0

- Toca el gato del reproductor para escuchar una recomendación. Si prefieres elegir tú, toca el micrófono de la fila inferior y di «Busca Me rehúso de Danny Ocean y reprodúcela», «Pausa» o «Siguiente canción». También puedes escribir. La elección usa la cola actual. Si el tema no figura en ella, Hibi lo inserta después del actual y salta a esa posición.
- En **Perfil → DJ Hibi** puedes escuchar **Natural**, **Suave** y **Enérgica** con **Probar voz** sin cambiar de canción. Elige **Tinta**, **Pulso**, **Cromo** o una foto de tu galería. La versión 1.8.0 incluía únicamente la voz española Dora de Kokoro-82M. Las frases cambian con el momento del día y la relación que tengas con la canción. La primera síntesis de una frase puede tardar. Se conserva una caché limitada de saludos en el teléfono.
- El permiso de micrófono se solicita al intentar dictar. Se escucha una petición por toque, hasta 15 segundos. Puedes detenerla tocando de nuevo el micrófono o cerrando el panel. Al salir de la app se detiene la captura. NyxBox no guarda grabaciones del micrófono.
- Se usa el reconocimiento local disponible a partir de Android 12 con el idioma español instalado. Si falta, puedes escribir o seleccionar expresamente el dictado del sistema para una petición. Este último puede usar internet. El análisis del historial, las órdenes rápidas, Cactus y la síntesis se ejecutan en el teléfono. Si no hay coincidencia en tu música y hay conexión, se consulta el catálogo elegido con los términos de búsqueda. El modo local evita esa consulta.
- Modificar una búsqueda de videoclip conserva el audio y la cola. Abrir un artista mientras llegan resultados ya no bloquea el buscador. Eliminar una canción repetida quita solo la fila elegida. La selección de calidad se mantiene para los rangos de una lectura y se vuelve a evaluar al abrir otra. Las portadas se pueden volver a guardar al borrar y descargar otra vez el mismo audio.

## Novedades de la 1.7.0

- Los álbumes de Biblioteca, perfiles y búsquedas de álbumes muestran la carátula, el artista y la duración cuando se conoce. **Reproducir** vuelve al orden normal y **Aleatorio** inicia una mezcla. Los botones superiores permiten descargar o crear una playlist.
- Abre **Personalizar** en el reproductor. **Ondas** recorta la imagen con un contorno ondulado y **Vinilo** muestra el brazo y el disco en movimiento. Las instalaciones nuevas abren Ondas. Se conserva el estilo guardado al actualizar. El vídeo y los estilos anteriores siguen disponibles.
- **A continuación** distingue la posición activa aunque se repita el mismo tema. Los índices corresponden a la cola de Media3. Arrastra el asa, toca una canción para saltar o pulsa la X de la fila para retirarla.
- Al salir se suspenden las animaciones y el medidor. Una vista temporal en memoria cubre el regreso hasta que WebView puede dibujar. La imagen se descarta al cambiar de pista, de tamaño o ante presión de memoria. Solo se usa en la misma actividad. Cada cambio de pista inserta la nueva imagen en el documento y retira la anterior aunque falle la red.
- **Perfil → Reproducción** ofrece calidad automática, máxima y ahorro. La selección automática se hace al abrir una fuente y al recuperarla. Se mantiene la codificación entre solicitudes de bytes. Si la pista se atasca, se intenta reabrir desde la posición actual hasta dos veces. Una pausa cancela los reintentos.
- En redes sin límite, la precarga adicional de la pista siguiente intenta guardar hasta 384 KiB. En redes medidas se desactiva por defecto. Si activas **Precarga con datos móviles**, puede guardar hasta 96 KiB de audio cerca del final, además del tráfico de consulta. El ahorro de datos y el búfer insuficiente impiden la precarga.
- Las descargas intentan conservar una carátula local independiente del widget. Al abrir una descarga anterior se intenta completar la imagen si falta. Hace falta conexión para obtenerla por primera vez. La disponibilidad y resolución dependen del proveedor.

### Probar en paralelo

El flujo [NyxBox Android](https://github.com/Box-Hibi/NyxBox/actions/workflows/nyxbox.yml) usa `-PnyxPreview -PnyxHibiTrial` para crear **NyxBox Pulso** con el identificador `io.github.boxhibi.nyxbox.preview.pulso`, SDK 36 y firma de prueba. La puedes instalar junto a NyxBox, NyxBox Prueba 1.8.0 y NyxBox Hibi 1.8.1. La variante adicional `-PnyxParallel` genera **NyxBox Radio** con el sufijo `.preview.pulsoradio` y permite probar esta entrega junto a Pulso 1.9.0. Los certificados temporales de GitHub Actions cambian entre compilaciones. Para actualizar una instalación en su lugar hay que conservar su clave de firma. La variante de prueba habitual sigue disponible con `-PnyxPreview` y la compilación normal conserva el identificador original y el SDK 37.

Las bibliotecas están separadas. Si quieres llevar tus favoritas a Pulso, abre **Perfil → Datos y almacenamiento → Exportar copia JSON** en la aplicación anterior. En NyxBox Pulso abre la misma pantalla y elige **Importar copia JSON**. La copia de la 1.8.0 incluye playlists, favoritos, letras y preferencias. El historial y las descargas permanecen en la aplicación anterior. Elige un nombre en la nueva edición y escucha música para que Hibi vaya conociendo tus gustos.

## Novedades de la 1.6.0

- **DJ Hibi** se abre con el gato de los auriculares en el reproductor. Al tocarlo, saluda y reproduce una elección. También puedes entrar en **Perfil → DJ Hibi** para escribir «pasa a la siguiente canción» o cambiar su imagen sin iniciar una recomendación.
- El teléfono ordena las canciones disponibles según artistas, favoritos, tiempo de escucha e historial. Da prioridad a la biblioteca local y penaliza las repeticiones recientes. Desde la 1.8 se conserva la cola. Sin conexión, añade primero archivos del teléfono.
- Cactus Compute Needle3 interpreta órdenes escritas y selecciona una herramienta del reproductor. El saludo en español lo sintetiza Kokoro-82M con la voz Dora. La primera síntesis puede tardar y se guarda en caché. Si falla el motor de voz, continúa la reproducción. Puedes seguir usando el teclado sin dar permiso al micrófono.
- **MediaSession** permite el control de la reproducción desde Android y clientes compatibles. Los controladores de otras aplicaciones tienen restricciones para modificar la cola, el volumen y la superficie de vídeo.
- **Compartir** en una canción o en las opciones de una playlist genera un JSON con enlaces y metadatos. Se omiten los archivos locales. Elige Discord u otra aplicación y decide dónde enviarlo. Para recibirlo, descarga el archivo y abre **Perfil → Comunidad → Abrir playlist o tema JSON**. Las copias completas de la biblioteca son privadas y deben mantenerse separadas.
- **Perfil → Comunidad** abre el [servidor de Discord](https://discord.gg/4eFGkYukW4) y el [catálogo de temas](themes/README.md). La galería funciona sin cuenta. La vinculación de perfil y Rich Presence están desactivadas en esta APK. Consulta [el estado de la integración](docs/COMUNIDAD.md).

## Novedades de la 1.5.0

- Al cambiar de canción en el mismo modo de reproducción se mantienen los botones y la barra. Se prepara la portada entrante antes de fundir la anterior. El gato con brillo indica la carga.
- **Inicio** incluye una campana con una bandeja vacía. No hay servidor de avisos conectado. El historial sigue en Biblioteca.
- El menú de una lista recomendada permite crear una playlist con su nombre y pistas. Las playlists personales admiten fotos desde la galería. El mosaico automático de cuatro carátulas incorpora el gato blanco. Favoritos conserva su portada automática.
- Toca el avatar en **Perfil** para elegir una imagen. Se guarda una copia cuadrada de tamaño reducido en el almacenamiento privado de la aplicación. Los archivos de fotos quedan fuera del respaldo JSON.
- En **Perfil → Control flotante**, concede el permiso de Android para mostrar sobre otras aplicaciones y sal de la app con una pista seleccionada. Arrastra el gato o tócalo para desplegar los controles. La X desactiva la burbuja.
- **Vídeo → Ajustar vídeo** permite desactivar el fondo difuminado. Se obtiene de fotogramas reducidos y se suspende en segundo plano.
- **Letra → Aa** incorpora cinco estilos y dos modos de sincronización. Se adaptaron el analizador LRC, los estilos de letras, el SVG animado y el diseño de widget aportados para esta versión. Los tiempos por palabra se estiman si el LRC solo marca líneas.
- El widget adicional **NyxBox · Letras** tiene controles, tiempo, progreso y tres líneas. Toca Palabra o Línea para alternar. Android actualiza el resaltado por intervalos y estima cada palabra dentro de su línea. La vista de la aplicación admite marcas de palabra reales.

## Novedades de la 1.4.0

- El audio conserva la pista y la posición cuando cambias a vídeo. En el ajuste de vídeo puedes elegir el encuadre y adelantar o retrasar el clip en pasos de medio segundo.
- En el menú de la canción actual, **Buscar videoclip** permite elegir otra coincidencia de YouTube Music o YouTube. Vimeo y Dailymotion se abren fuera de la aplicación. **Elegir vídeo del teléfono** permite reproducir un archivo local en silencio sobre el audio actual.
- Inicio avanza automáticamente por las portadas. Las listas usan la portada de un tema o un mosaico cuando hay cuatro distintas. Los títulos largos se desplazan y se conservan los nombres originales del catálogo.
- En **Personalizar**, cambia el acento con un selector de tono y código hexadecimal o usa el de la portada o el neutro. La onda avanza durante la reproducción. Las barras y el ecualizador muestran las frecuencias del audio decodificado. Arrastra los puntos de la curva para ajustar las cinco bandas.
- **Letra** usa la portada difuminada y oculta los controles tras tres segundos. Toca para recuperarlos. El icono de idioma abre la traducción al español cuando Android dispone del servicio. La importación LRC está dentro de **Aa**.
- El widget carga la portada y adapta su color. El icono pequeño de las notificaciones es el gato monocromo.

## Funciones anteriores

- El gato claro es el ícono de Android. Al abrir la aplicación se dibuja el contorno durante la preparación de la vista. La animación funciona sin consultar el catálogo.
- Toca un destino de la barra flotante o desliza el indicador entre las cuatro pestañas. Los botones reaccionan al toque con una deformación breve y un giro del símbolo.
- Durante la carga aparecen siluetas con un reflejo en movimiento. El gato curioso acompaña las búsquedas. Si falla la petición se mantiene el acceso a la colección local y al reintento.
- Las portadas destacadas y el reproductor solicitan versiones más grandes en los servidores compatibles. Se conserva la miniatura mientras se decodifica la imagen. Las listas públicas de Inicio utilizan una canción de la lista o un símbolo de colección. La resolución depende del material disponible.
- En un perfil de artista, la imagen ocupa la cabecera. La descripción, los suscriptores y las publicaciones aparecen cuando el catálogo los proporciona.
- Las descargas verifican los fragmentos, el tamaño y la existencia de una pista de audio antes de aparecer en Biblioteca. Las descargas en curso muestran su avance y las fallidas se pueden reintentar.

## Primeros pasos

1. Elige un nombre opcional en la bienvenida. Puedes cambiarlo después en **Perfil**.
2. En **Inicio**, desliza la portada destacada o toca una canción de **Selección rápida**. El botón de actualización vuelve a consultar el catálogo. Las secciones disponibles dependen de la respuesta de YouTube Music. La selección pública puede diferir de la de tu cuenta.
3. En **Buscar**, elige una canción, un vídeo, un artista, un álbum o una lista. También puedes pegar una URL pública compatible. **Mi música** busca en tu colección. Para añadir archivos del teléfono, abre **Biblioteca → +**.
4. Toca el minirreproductor. Desliza la portada hacia un lado para cambiar de pista, hacia arriba para abrir **A continuación** y hacia abajo para minimizar. Arrastra el asa de una canción para reordenar la cola.
5. Mantén pulsada la portada para abrir **Personalizar**. Compara las ocho vistas previas y toca una para aplicarla. Prueba los botones **Cristal**, **Cuadrado** y **Aro** y las barras **Onda**, **Luz** y **Tramos**. También puedes editar el fondo, la presentación de Inicio y el movimiento.
6. Abre **Letra** y toca **Aa** para ajustar el tamaño, la alineación y la animación. Toca una línea con marca de tiempo para escucharla. Puedes importar un archivo LRC y corregir el desfase.
7. Para un tema compatible, alterna **Canción** y **Vídeo**. Algunas publicaciones solo muestran una imagen fija. Usa **Buscar videoclip** en el menú de la canción para elegir otro resultado.
8. **Perfil → Reproducción** reúne velocidad, calidad, ahorro de datos, omisión de silencios, resolución de vídeo y temporizador. **Sonido** permite ajustar el ecualizador, los graves y la virtualización cuando el dispositivo los admite.

Al añadir una pista a favoritos, el gato enamorado aparece unos instantes. El gato dormido acompaña el temporizador. **Personalizar → Movimiento → Sin animación** reduce los efectos de la interfaz.

## Música en línea y sin conexión

- Inicio combina secciones públicas de YouTube Music y listas de éxitos del país. Los carruseles personales de escuchas y listas se muestran por separado. Al actualizar se conserva la última selección disponible. La primera carga necesita internet.
- La búsqueda usa NewPipe Extractor. Puedes elegir YouTube Music, SoundCloud o Bandcamp en los filtros. Algunas búsquedas de canciones y colecciones prueban también la búsqueda general de YouTube. La radio de una canción de YouTube consulta la cola relacionada en YouTube Music.
- Media3 reproduce archivos locales, audio HTTPS progresivo y vídeo compatible. El segundo reproductor silenciado intenta cargar primero una pista de vídeo y después una combinada. Si ambas fallan, el principal sigue reproduciendo el audio. El catálogo puede exigir una cuenta, cambiar su formato o carecer de transmisiones compatibles.
- Máxima elige la mayor tasa de bits declarada de las variantes de audio compatibles. El ahorro de datos prefiere una tasa inferior y vídeo de 360p. Las resoluciones 360p, 720p y 1080p son preferencias. La fuente y los códecs del teléfono determinan la calidad efectiva.
- La sesión del sistema y el widget ofrecen controles de reproducción. Los límites de batería de Android pueden afectar al servicio en segundo plano.
- Guarda únicamente música que tengas permiso de descargar. Las descargas privadas se procesan una por vez, hasta 350 MB por archivo. Mantén abierta la app hasta que terminen. Si falta la letra de un tema compatible, se solicita a YouTube Music por identificador. La traducción opcional entrega el texto al servicio de Android o a la aplicación elegida. Las copias JSON incluyen metadatos, preferencias y listas. Guarda aparte los archivos de audio.

## Importar playlists

En **Biblioteca**, pulsa el botón de enlace junto a la lupa para importar. El signo + sigue permitiendo crear playlists. Se admiten enlaces públicos de YouTube, YouTube Music, SoundCloud y Bandcamp.

También puedes pegar una dirección de playlist de `open.spotify.com` o `music.apple.com`. Se leen las canciones visibles de la página pública. La búsqueda comprueba el título y el artista contra el catálogo reproducible de NyxBox y conserva el orden de las coincidencias. Puedes detener la búsqueda y usar los resultados encontrados, revisar el nombre o editar la portada antes de guardar. El proceso no transmite audio de Spotify o Apple, no inicia sesión y no sincroniza cambios futuros. Las vistas públicas pueden estar incompletas, cambiar de formato o dejar de funcionar. Las playlists privadas y los enlaces acortados no se admiten. La recuperación de copias JSON sigue en Perfil.

## Compilar

Usa JDK 21, Android SDK 37 y Build Tools 36.0.0. Se incluye el wrapper de Gradle 9.7.1. Android Studio puede crear el archivo local.properties o puedes configurar ANDROID_HOME. Instala Node.js 20 o posterior y el NDK 27.0.12077973. Define ANDROID_HOME o ANDROID_NDK_HOME para localizar el NDK. La primera preparación descarga componentes de Maven Central, Hugging Face y GitHub, comprueba SHA-256 y compila la interfaz nativa para arm64-v8a y armeabi-v7a. Gradle también necesita Google Maven y JitPack. Los archivos de app/local quedan fuera de Git.

```sh
git clone https://github.com/Box-Hibi/NyxBox.git
cd NyxBox
node tools/prepare.mjs
# Antes de compilar, genera las voces siguiendo el paso de abajo.
./gradlew :app:assembleDebug
```

Para generar el banco de voz, sigue los pasos **Render local radio spots** y **Verify radio library** del [flujo de compilación](.github/workflows/nyxbox.yml) en Linux. Instala Python 3.11, espeak-ng, NumPy y ONNX Runtime. Descarga el modelo de renderizado de precisión completa, comprueba su SHA-256 y ejecuta `python3 tools/voicebank.py`. Se generan 66 archivos WAV y un índice en `app/local/assets/air`. El modelo grande se usa solo al compilar. Para compilar desde otro sistema se puede copiar esa carpeta desde Linux.

En Windows, después de preparar los recursos, ejecuta `gradlew.bat :app:assembleDebug`. El instalador se genera en `app/build/outputs/apk/debug/app-debug.apk`. El mínimo declarado es Android 8.0 (API 26). Usa una versión actualizada de Android System WebView. La firma de prueba pertenece al equipo de compilación. Si cambias la clave de firma, Android exigirá desinstalar la versión anterior para instalar otra con el mismo identificador. Exporta tu biblioteca antes.

## Arquitectura

| Componente | Responsabilidad |
| --- | --- |
| MainActivity | WebView con recursos locales, selector de documentos, gestión de ventanas, mensajes entre interfaz y servicio y superficie de vídeo. |
| Deck | Servicio Media3, ExoPlayer, cola, sesión, efectos, descargas en serie y registro de escucha. |
| Hibi, HibiRadio, HibiWords, HibiMic, HibiClips, LocalDictation, HibiVoice y Dora | Programación de radio, reconocimiento por toque, banco de voz bilingüe y síntesis local con ONNX Runtime. |
| LyricSearch | Solicitudes concurrentes de letras, conversión de TTML y créditos. |
| Community y ShareFile | Catálogo público, flujos de Discord y archivos JSON de solo lectura. |
| MusicFeed | Lectura de secciones públicas, colecciones y radio de YouTube Music. |
| Catalog | Búsqueda de metadatos, resolución temporal de transmisiones y consulta de letras. |
| Vault | Archivos elegidos con el selector de Android, arte local, descargas y limpieza de las pistas de demostración de versiones anteriores. |
| NowWidget | Mandos de reproducción desde la pantalla de inicio de Android. |
| assets | Interfaz en HTML, CSS y JavaScript. Usa iconos SVG y carátulas del proveedor o del archivo elegido. |

## Datos y créditos

NyxBox consulta el catálogo web sin iniciar sesión mediante una integración no oficial. No admite sincronización de cuentas. Usa el estado de la conexión para limitar la precarga. La caché es temporal y las descargas son independientes. Al cargar Inicio, buscar o reproducir en línea se contacta al proveedor elegido y a sus servidores de contenido. Las carátulas remotas también requieren conexión. La búsqueda de letras comparte el título, el artista y la duración con LRCLIB, el identificador de vídeo con YouTube Music y Unison, o el título y artista con Unison cuando no existe ese identificador. Si faltan resultados, lyrics.ovh recibe título y artista. Las copias JSON pueden contener rutas de documentos, datos de la biblioteca y letras. Guárdalas en un lugar privado. No se incluyen claves de servicios ni de firma en este repositorio.

El ícono, el trazado inicial y los estados animados del gato adaptan los vectores proporcionados por el responsable del proyecto. La navegación se inspira en [Mochy Music](https://github.com/realidkroo/Mochy-Music) de realidkroo. La app utiliza [AndroidX Media3](https://github.com/androidx/media), [NewPipe Extractor](https://github.com/TeamNewPipe/NewPipeExtractor/tree/v0.27.1) y [LRCLIB](https://lrclib.net/). No hay afiliación con estos proyectos ni con las plataformas musicales. Respeta las condiciones de cada proveedor y los permisos de los titulares de la música.

Los modelos locales son [Needle3](https://huggingface.co/Cactus-Compute/needle3) de Cactus Compute y [Kokoro-82M](https://huggingface.co/hexgrad/Kokoro-82M) de hexgrad con [pesos ONNX](https://huggingface.co/onnx-community/Kokoro-82M-v1.0-ONNX). El archivo tools/prepare.mjs documenta los componentes, versiones y sumas de comprobación.

El código se distribuye bajo la licencia GNU GPL v3 incluida en el repositorio. Las dependencias conservan sus respectivas licencias.

Los audios de la emisora se generan con Kokoro y los perfiles ef_dora y af_heart. El reconocimiento opcional utiliza [Vosk](https://alphacephei.com/vosk/) y sus [modelos de inglés y español](https://alphacephei.com/vosk/models). Las letras adicionales proceden de [Unison](https://github.com/better-lyrics/unison) y [lyrics.ovh](https://lyricsovh.docs.apiary.io/). Esta integración de Unison está destinada al proyecto abierto bajo GPLv3 con acceso gratuito a las letras. Los créditos enlazados aparecen al final de la letra.
