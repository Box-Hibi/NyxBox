# Pantallas, navegación y experiencia

La referencia es la versión de Android descrita en la [guía de Mochy](https://mochy.fun/wiki/) y en su [grafo de navegación](https://github.com/realidkroo/Mochy-Music/blob/main/app/src/main/kotlin/com/mochyy/mochymusic/ui/screens/NavigationBuilder.kt). La comparación describe cómo se recorre cada producto y qué se puede probar en NyxBox 1.3.0.

## Estructura

| Pantalla | Flujo observado en Mochy | Resolución en NyxBox |
| --- | --- | --- |
| Bienvenida | Perfil, importación opcional y comprobación de desenfoque. | Nombre opcional. El nombre se escribe directamente sobre el fondo. Se consulta el catálogo al entrar. La importación queda en Biblioteca y el desenfoque en Perfil. |
| Inicio | Carrusel de sugerencias, temas recientes y selecciones personales. | Hasta seis portadas destacadas y dieciocho temas de acceso rápido, vídeos y secciones del catálogo público de YouTube Music. Las recomendaciones no usan el historial privado del teléfono. |
| Buscar | Géneros y estados de ánimo, resultados por tipo y acceso a páginas de detalle. | Catálogo y biblioteca, filtros por tipo y selección manual dentro del botón de ajustes. Las coincidencias locales se muestran mientras se esperan los resultados de internet. |
| Biblioteca | Filtros por procedencia, música local, importaciones, caché y descargas. | Vista general, locales, descargas, listas, artistas y álbumes. Los accesos rápidos abren favoritos, historial y más sonadas. |
| Colección | Páginas de artista, álbum, lista y secciones del inicio. | El artista tiene foto inmersiva, descripción breve, seguidores y álbumes según la fuente. Las listas conservan duración, reproducción, mezcla y descarga. Una lista propia también permite añadir, renombrar, quitar canciones y eliminar. |
| Perfil | Estadísticas, recapitulaciones y acceso a ajustes. | Nombre y avatar editables, minutos, canciones, favoritos, ranking por período, aspecto, sonido, fuentes, temporizador y copias. |
| Minirreproductor | Barra sobre las pestañas con acceso al reproductor. | Permanece activo al navegar. Muestra el progreso y permite pausar y pasar a la siguiente canción. Un toque o un gesto hacia arriba abre la portada. |
| Reproductor | Portada, información del formato, reproducción, vídeo y varios estilos. | Modos Inmersivo, Esencial, Tocadiscos, Instantánea, Disco y Nocturno. El selector Canción / Vídeo aparece en pistas compatibles. El origen y los datos técnicos quedan fuera de los controles. |
| Letras y cola | Letras temporizadas y acciones sobre las siguientes pistas. | Paneles sobre el reproductor. El primero admite LRC, corrección de tiempo, tres modos de resaltado y tamaño ajustable. El segundo permite saltar, arrastrar por el asa, quitar y guardar la cola. |
| Sonido | Ecualización, efectos, calidad de audio, mezcla y simulación espacial. | Cinco controles de ecualización, perfiles, refuerzo de graves, virtualización del dispositivo y selección de calidad. |

## Identidad y movimiento

El ícono usa la variante clara con su disco turquesa sobre lila. El primer dibujo traza la silueta y revela los ojos. La vista de inicio se retira cuando la interfaz local está lista, sin esperar respuestas musicales. La barra inferior sigue el gesto de arrastre y se ensancha al saltar entre destinos.

El gato curioso mueve una oreja, parpadea y emite dos ondas mientras se consulta el catálogo. Al marcar una canción como favorita, aparece el contorno con ojos de corazón. Al quitar la marca se cancela este efecto. En el temporizador, el dibujo dormido respira y muestra dos letras pequeñas animadas.

Las siluetas de carga imitan el tamaño de las portadas y las líneas de título. Se conservan resultados locales mientras responde la red. Si vuelve la conexión se vuelve a intentar la carga pendiente de Inicio o la búsqueda fallida.

## Recorridos

- **Escuchar una canción**. Buscar → resultado → minirreproductor → portada → letra o cola. El audio continúa al regresar a cualquiera de las cuatro pestañas.
- **Preparar música sin conexión**. Biblioteca → + → seleccionar archivos. Para una canción en línea autorizada, menú de la pista → descargar → confirmar → Biblioteca → Descargas.
- **Crear una lista**. Biblioteca → Crear lista → nombre → añadir canciones. El menú de una pista permite enviarla a cualquier lista. También se puede guardar una búsqueda o la cola completa.
- **Personalizar**. Perfil → Apariencia o pulsación larga en la portada. El carrusel de estilos muestra una vista previa de la canción. Selecciona un diseño y ajusta el fondo, los botones, el progreso, el color, la tipografía y las esquinas. Los cambios se guardan en el dispositivo.
- **Volver**. El gesto Atrás cierra primero el panel, después el reproductor y luego el detalle. Desde una pestaña secundaria vuelve a Inicio. Al salir de Inicio, la actividad pasa al fondo.

## Decisiones visuales

La referencia visual son las [capturas de Mochy](https://github.com/realidkroo/Mochy-Music/tree/main/fastlane/metadata/android/en-US/images/phoneScreenshots). NyxBox usa su propia marca, las carátulas de cada publicación y un editor de estilos con vista previa. El fondo negro deja que el color de cada portada domine el reproductor. La barra inferior tiene cuatro destinos y un indicador que se desplaza entre ellos.

El carrusel mueve la imagen y el texto a distintas velocidades. Al tocar el minirreproductor, la carátula se amplía hacia la posición que ocupa en el reproductor. Al arrastrarla, la imagen sigue el gesto y cambia de pista o se contrae. El indicador de reproducción cambia sin reconstruir la portada. La opción **Sin animación** y la preferencia de movimiento reducido del sistema desactivan los efectos.

## Detalles del reproductor

La separación de ajustes se inspira en el [editor de Mochy](https://github.com/realidkroo/Mochy-Music/blob/main/app/src/main/kotlin/com/mochyy/mochymusic/ui/player/PlayerStudioOverlays.kt). La vista previa permite distinguir la proporción de la portada y la disposición de los controles antes de cerrar el panel. El gesto largo en la carátula abre el editor tras 550 ms.

La [presentación animada de las letras](https://github.com/realidkroo/Mochy-Music/blob/main/app/src/main/kotlin/com/mochyy/mochymusic/ui/player/LyricsGlowLine.kt) orientó los controles de NyxBox. **Aa** cambia el tamaño de 20 a 56 px y permite centrar, alinear a la izquierda o atenuar los versos secundarios. **Karaoke** estima cuánto resaltar con el tiempo transcurrido entre dos líneas. **Elevar** anima la entrada del verso y **Fijo** cambia el resaltado sin desplazamiento suave. La precisión corresponde a las marcas de tiempo del archivo. Las letras sin ellas se leen manualmente.

El asa de dos líneas de **A continuación** permite desplazar una canción y acercarla a los bordes para hacer avanzar la lista. El servicio mueve el elemento de la cola sin reiniciar el reproductor. El asa también admite las flechas arriba y abajo del teclado.

## Origen de las recomendaciones

NyxBox solicita Inicio y las listas de éxitos de Ecuador a YouTube Music. Da acceso a las listas, álbumes y artistas y abre algunas colecciones para llenar la selección rápida. La sección de vídeos agrupa publicaciones identificadas como clips. Cuando solo hay canciones, las tarjetas **Buscar videoclips** buscan versiones por título y artista.

La selección pública no requiere credenciales y puede variar por región o disponibilidad. Los géneros son atajos de búsqueda. La app guarda la respuesta reciente para la siguiente apertura y permite actualizarla. Si la primera conexión falla, ofrece reintentar o abrir la búsqueda. Al actualizar se retiran las pistas de demostración de versiones anteriores.

## Reproducción y tiempos de espera

En el [servicio de reproducción de Mochy](https://github.com/realidkroo/Mochy-Music/blob/main/app/src/main/kotlin/com/mochyy/mochymusic/playback/MusicService.kt) se observan precarga, recuperación de enlaces y reintentos limitados. Estas ideas orientaron las siguientes decisiones de implementación en NyxBox.

1. Se comprueba el archivo local antes de consultar un servicio. Para escuchar una pista en línea, se solicitan al extractor los formatos disponibles de la canción. Las operaciones simultáneas para una misma pista y modo comparten el resultado.
2. La caché de Media3 conserva hasta 96 MiB. Las direcciones temporales se reutilizan durante un máximo de quince minutos. Los bytes de distintas versiones de un audio se guardan con claves separadas.
3. Tras tres segundos de reproducción estable, se intenta preparar hasta 384 KiB de la pista siguiente en redes sin medición. Se omite con ahorro de datos, repetición de una sola pista o temporizador al final de la canción.
4. Si falla el audio en línea, se intenta otra variante disponible de la misma grabación y se renueva el enlace. Hay hasta dos reintentos consecutivos. Una pausa o cambio de pista anula el reintento pendiente. Después de veinte segundos de reproducción estable se restablece el contador.
5. La búsqueda conserva en memoria hasta veinte consultas durante cinco minutos. Si el catálogo no responde, las coincidencias del teléfono permanecen accesibles. Las fuentes se pueden elegir en los filtros de Buscar.

## Archivos y portadas

Una respuesta parcial de audio puede incluir un tamaño que corresponde solo al fragmento actual. El descargador valida el rango recibido, solicita el tramo siguiente y descarta respuestas truncadas. Si falla, intenta otra variante o renueva la dirección temporal. El archivo se guarda en el espacio privado de la app y se registra en la biblioteca después de detectar una pista de audio. La cola de transferencias es temporal.

La interfaz reutiliza imágenes decodificadas cuando llegan secciones adicionales. Pide la imagen de mayor tamaño para la portada visible y conserva la anterior al cambiar de pista hasta que se cargue la siguiente. Al importar audio local se conserva más detalle de la imagen incrustada que en la versión anterior.

## Interacción en la versión 1.4

- El carrusel hace una pausa al tocarlo, abrir el reproductor o entrar en un panel. Las preferencias de movimiento reducido detienen su avance automático.
- El reproductor principal marca el tiempo. El de imagen corrige desviaciones superiores a 320 ms y permite ajustar un desfase manual para intros. El cambio de pista cierra el clip. Si las versiones contienen cortes diferentes, un único desfase puede resultar insuficiente.
- La vista de sonido lee 32 bandas del audio PCM de 16 bits mientras está visible. La curva de cinco puntos representa los ajustes del usuario y las barras muestran energía relativa por frecuencia. Al pausar se conserva la última lectura. La onda es una animación visual.
- Al tocar el texto con los controles ocultos se muestran de nuevo. Con los controles visibles, tocar una línea sincronizada mueve la reproducción. Traducir usa el servicio de Android 12 o posterior cuando está disponible. Si falla, el usuario puede abrir una aplicación externa.

## Diferencias de alcance

Esta versión no cubre todas las funciones de Mochy. No incorpora inicio de sesión ni sincronización de cuentas de plataformas, Discord, scrobbling, salas sociales, tienda de módulos, audio por buses, fundido cruzado, simulación 3D de sala, traducción o letras flotantes, Chromecast, interfaces específicas de Android Auto o TV, actualizador integrado ni copia automática en la nube. Tampoco garantiza reproducción, descarga o vídeo para cada resultado de un catálogo externo. Las listas externas se importan mediante enlaces públicos compatibles o CSV.
