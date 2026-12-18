# Pantallas, navegación y experiencia

La referencia es la versión de Android descrita en la [guía de Mochy](https://mochy.fun/wiki/) y en su [grafo de navegación](https://github.com/realidkroo/Mochy-Music/blob/main/app/src/main/kotlin/com/mochyy/mochymusic/ui/screens/NavigationBuilder.kt). La comparación describe cómo se recorre cada producto y qué se puede probar en NyxBox 1.1.0.

## Estructura

| Pantalla | Flujo observado en Mochy | Resolución en NyxBox |
| --- | --- | --- |
| Bienvenida | Perfil, importación opcional y comprobación de desenfoque. | Nombre opcional. Se puede escuchar en el primer inicio. La importación queda en Biblioteca y el desenfoque en Perfil. |
| Inicio | Carrusel de sugerencias, temas recientes y selecciones personales. | Portada panorámica con desplazamiento lateral, reproducción y favorito. Debajo se agrupan escuchas recientes, listas, géneros y selección aleatoria. El historial y las estadísticas determinan el orden de la mezcla. |
| Buscar | Géneros y estados de ánimo, resultados por tipo y acceso a páginas de detalle. | Catálogo y biblioteca, filtros por tipo y selección manual dentro del botón de ajustes. Las coincidencias locales se muestran mientras se esperan los resultados de internet. |
| Biblioteca | Filtros por procedencia, música local, importaciones, caché y descargas. | Vista general, locales, descargas, listas, artistas y álbumes. Los accesos rápidos abren favoritos, historial y más sonadas. |
| Colección | Páginas de artista, álbum, lista y secciones del inicio. | Cabecera con portada, duración, reproducción, mezcla, descarga y lista de pistas. Una lista propia también permite añadir, renombrar, quitar canciones y eliminar. |
| Perfil | Estadísticas, recapitulaciones y acceso a ajustes. | Nombre y avatar editables, minutos, canciones, favoritos, ranking por período, aspecto, sonido, fuentes, temporizador y copias. |
| Minirreproductor | Barra sobre las pestañas con acceso al reproductor. | Permanece activo al navegar. Muestra el progreso y permite pausar y pasar a la siguiente canción. Un toque o un gesto hacia arriba abre la portada. |
| Reproductor | Portada, información del formato, reproducción, vídeo y varios estilos. | Modos Inmersivo, Estudio, Vinilo y Póster, fondo de portada, progreso, favorito, cola y letra. El origen y los datos técnicos quedan fuera de los controles. |
| Letras y cola | Letras temporizadas y acciones sobre las siguientes pistas. | Paneles sobre el reproductor. El primero admite LRC y corrección de tiempo. El segundo permite saltar, reordenar, quitar y guardar la cola. |
| Sonido | Ecualización, efectos, calidad de audio, mezcla y simulación espacial. | Cinco controles de ecualización, perfiles, refuerzo de graves, virtualización del dispositivo y selección de calidad. |

## Recorridos

- **Escuchar una canción**. Buscar → resultado → minirreproductor → portada → letra o cola. El audio continúa al regresar a cualquiera de las cuatro pestañas.
- **Preparar música sin conexión**. Biblioteca → + → seleccionar archivos. Para una canción en línea autorizada, menú de la pista → descargar → confirmar → Biblioteca → Descargas.
- **Crear una lista**. Biblioteca → Crear lista → nombre → añadir canciones. El menú de una pista permite enviarla a cualquier lista. También se puede guardar una búsqueda o la cola completa.
- **Personalizar**. Perfil → Apariencia o pulsación larga en la portada. Toca el destello para acceder a las miniaturas de cada estilo. Permite elegir avatar en Perfil, color, tipografía, esquinas, navegación flotante y velocidad de animación. Los cambios se guardan en el dispositivo.
- **Volver**. El gesto Atrás cierra primero el panel, después el reproductor y luego el detalle. Desde una pestaña secundaria vuelve a Inicio. Al salir de Inicio, la actividad pasa al fondo.

## Decisiones visuales

La referencia visual son las [capturas de Mochy](https://github.com/realidkroo/Mochy-Music/tree/main/fastlane/metadata/android/en-US/images/phoneScreenshots). NyxBox usa su propia marca, tres ilustraciones originales y un destello como atajo de personalización. El fondo negro deja que el color de cada portada domine el reproductor. La barra inferior tiene cuatro destinos y un indicador que se desplaza entre ellos.

El carrusel mueve la imagen y el texto a distintas velocidades. Al tocar el minirreproductor, la carátula se amplía hacia la posición que ocupa en el reproductor. Al arrastrarla, la imagen sigue el gesto y cambia de pista o se contrae. El indicador de reproducción cambia sin reconstruir la portada. La opción **Sin animación** y la preferencia de movimiento reducido del sistema desactivan los efectos.

## Reproducción y tiempos de espera

En el [servicio de reproducción de Mochy](https://github.com/realidkroo/Mochy-Music/blob/main/app/src/main/kotlin/com/mochyy/mochymusic/playback/MusicService.kt) se observan precarga, recuperación de enlaces y reintentos limitados. Estas ideas orientaron las siguientes decisiones de implementación en NyxBox.

1. Se comprueba el archivo local antes de consultar un servicio. Para escuchar una pista en línea, se solicitan al extractor los formatos disponibles de la canción. Las operaciones simultáneas para una misma pista y modo comparten el resultado.
2. La caché de Media3 conserva hasta 96 MiB. Las direcciones temporales se reutilizan durante un máximo de quince minutos. Los bytes de distintas versiones de un audio se guardan con claves separadas.
3. Tras tres segundos de reproducción estable, se intenta preparar hasta 384 KiB de la pista siguiente en redes sin medición. Se omite con ahorro de datos, repetición de una sola pista o temporizador al final de la canción.
4. Si falla el audio en línea, se intenta otra variante disponible de la misma grabación y se renueva el enlace. Hay hasta dos reintentos consecutivos. Una pausa o cambio de pista anula el reintento pendiente. Después de veinte segundos de reproducción estable se restablece el contador.
5. La búsqueda conserva en memoria hasta veinte consultas durante cinco minutos. Si el catálogo no responde, las coincidencias del teléfono permanecen accesibles. Las fuentes se pueden elegir en los filtros de Buscar.

## Diferencias de alcance

Esta versión no cubre todas las funciones de Mochy. No incorpora inicio de sesión ni sincronización de cuentas de plataformas, Discord, scrobbling, salas sociales, tienda de módulos, audio por buses, fundido cruzado, simulación 3D de sala, traducción o letras flotantes, Chromecast, interfaces específicas de Android Auto o TV, actualizador integrado ni copia automática en la nube. Tampoco garantiza reproducción, descarga o vídeo para cada resultado de un catálogo externo. Las listas externas se importan mediante enlaces públicos compatibles o CSV.

Los títulos y artistas de las tres pistas integradas son ficticios. El audio se sintetiza localmente y permite comprobar la cadena completa de reproducción sin utilizar un catálogo externo.
