# Pantallas, navegación y experiencia

La referencia es la versión de Android descrita en la [guía de Mochy](https://mochy.fun/wiki/) y en su [grafo de navegación](https://github.com/realidkroo/Mochy-Music/blob/main/app/src/main/kotlin/com/mochyy/mochymusic/ui/screens/NavigationBuilder.kt). La comparación describe cómo se recorre cada producto y qué se puede probar en NyxBox 1.0.0.

## Estructura

| Pantalla | Flujo observado en Mochy | Resolución en NyxBox |
| --- | --- | --- |
| Bienvenida | Perfil, importación opcional y comprobación de desenfoque. | Nombre opcional. Se puede escuchar en el primer inicio. La importación queda en Biblioteca y el desenfoque en Perfil. |
| Inicio | Carrusel de sugerencias, temas recientes y selecciones personales. | Carrusel con la última escucha y tres sesiones originales, carriles de historial y favoritos, géneros y selección aleatoria. El historial y las estadísticas determinan el orden de la mezcla. |
| Buscar | Géneros y estados de ánimo, resultados por tipo y acceso a páginas de detalle. | Buscador con espera breve mientras se escribe, selección de fuente, filtros por entidad y búsqueda local. Al cambiar de consulta se ignoran respuestas antiguas. |
| Biblioteca | Filtros por procedencia, música local, importaciones, caché y descargas. | Vista general, locales, descargas, listas, artistas y álbumes. Los accesos rápidos abren favoritos, historial y más sonadas. |
| Colección | Páginas de artista, álbum, lista y secciones del inicio. | Cabecera con portada, duración, reproducción, mezcla, descarga y lista de pistas. Una lista propia también permite añadir, renombrar, quitar canciones y eliminar. |
| Perfil | Estadísticas, recapitulaciones y acceso a ajustes. | Nombre editable, minutos, canciones, favoritos, ranking por período, aspecto, sonido, fuentes, temporizador y copias. |
| Minirreproductor | Barra sobre las pestañas con acceso al reproductor. | Permanece activo al navegar. Muestra progreso y ofrece favorito, pausa y siguiente. Un toque o un gesto hacia arriba abre la portada. |
| Reproductor | Portada, información del formato, reproducción, vídeo y varios estilos. | Modos Estudio, Vinilo y Póster, fondo de portada, posición, formato, velocidad, salida a ajustes de audio, vídeo compatible y controles de sesión. |
| Letras y cola | Letras temporizadas y acciones sobre las siguientes pistas. | Paneles sobre el reproductor. El primero admite LRC y corrección de tiempo. El segundo permite saltar, reordenar, quitar y guardar la cola. |
| Sonido | Ecualización, efectos, calidad de audio, mezcla y simulación espacial. | Cinco controles de ecualización, perfiles, refuerzo de graves, virtualización del dispositivo y selección de calidad. |

## Recorridos

- **Escuchar una canción**. Buscar → proveedor → resultado → minirreproductor → portada → letra o cola. El audio continúa al regresar a cualquiera de las cuatro pestañas.
- **Preparar música sin conexión**. Biblioteca → + → seleccionar archivos. Para una canción en línea autorizada, menú de la pista → descargar → confirmar → Biblioteca → Descargas.
- **Crear una lista**. Biblioteca → Crear lista → nombre → añadir canciones. El menú de una pista permite enviarla a cualquier lista. También se puede guardar una búsqueda o la cola completa.
- **Personalizar**. Perfil → Apariencia o pulsación larga en la portada. Los cambios se guardan en el dispositivo.
- **Volver**. El gesto Atrás cierra primero el panel, después el reproductor y luego el detalle. Desde una pestaña secundaria vuelve a Inicio. Al salir de Inicio, la actividad pasa al fondo.

## Decisiones visuales

El fondo oscuro, el acento lavanda y los paisajes generados para las pistas locales forman la identidad de NyxBox. Las acciones principales aparecen junto al contenido, las secundarias en un panel inferior. La portada pasa a la izquierda en horizontal. El minirreproductor comparte la sesión de audio con la notificación y el widget.

## Diferencias de alcance

Esta versión no cubre todas las funciones de Mochy. No incorpora inicio de sesión ni sincronización de cuentas de plataformas, Discord, scrobbling, salas sociales, tienda de módulos, audio por buses, fundido cruzado, simulación 3D de sala, traducción o letras flotantes, Chromecast, interfaces específicas de Android Auto o TV, actualizador integrado ni copia automática en la nube. Tampoco garantiza reproducción, descarga o vídeo para cada resultado de un catálogo externo. Las listas externas se importan mediante enlaces públicos compatibles o CSV.

Los títulos y artistas de las tres pistas integradas son ficticios. El audio se sintetiza localmente y permite comprobar la cadena completa de reproducción sin utilizar un catálogo externo.
