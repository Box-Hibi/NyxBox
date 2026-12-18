# NyxBox

Reproductor de música para Android con interfaz en español. La biblioteca, las preferencias y el historial se guardan en el teléfono. La versión 1.1.0 incluye tres instrumentales originales que puedes reproducir en modo avión.

[Mapa de pantallas y comparación funcional](docs/EXPERIENCIA.md) · [Pruebas de la versión 1.1.0](docs/PRUEBAS.md) · [Licencia](LICENSE)

## NyxBox 1.1.0 en Android

<p>
  <img src="docs/inicio.webp" width="285" alt="Inicio de NyxBox con el carrusel y los accesos flotantes">
  <img src="docs/reproductor.webp" width="285" alt="Portada de Órbita violeta en el reproductor inmersivo">
</p>

Capturas de un emulador Android con una de las tres pistas integradas.

## Primeros pasos

1. Abre la app y elige un nombre opcional para tu perfil.
2. En **Inicio**, toca **Reproducir** sobre la portada. En **Biblioteca → +**, selecciona una o varias canciones del teléfono. NyxBox conserva el acceso a los archivos elegidos.
3. En **Buscar**, escribe un título, un artista o una URL pública. El botón de filtros permite cambiar la fuente. La pestaña **Mi música** filtra el contenido del dispositivo y de las listas guardadas.
4. Toca la barra de reproducción para abrir la carátula. Deslízala a los lados para cambiar de pista, hacia arriba para ver la cola y hacia abajo para volver. Una pulsación larga permite elegir el estilo.
5. En **Perfil**, abre **Sonido**, **Apariencia** o **Datos y almacenamiento**. Para añadir el widget, utiliza el selector de widgets de Android.

## Funciones y límites

- Reproducción mediante Media3, sesión multimedia del sistema, cola editable, modo aleatorio, repetición, velocidad y temporizador. El sistema puede limitar la actividad en segundo plano.
- Favoritos, historial, listas, artistas y álbumes de la biblioteca. La importación de listas admite enlaces públicos compatibles, CSV y copias JSON de NyxBox.
- Búsqueda pública con NewPipe Extractor en YouTube Music, SoundCloud y Bandcamp. Las categorías disponibles cambian según la fuente. Algunos resultados de YouTube Music usan como alternativa la búsqueda general de YouTube. La búsqueda y el acceso a las transmisiones dependen de servicios externos.
- Para reproducir o guardar contenido en línea, esta versión necesita una pista progresiva HTTPS compatible. Algunos servicios solo ofrecen HLS, formatos separados, contenido restringido o acceso con cuenta. Esas pistas pueden fallar. El vídeo requiere una variante progresiva con audio y vídeo juntos.
- Descargas privadas de pistas autorizadas, una por vez. Mantén abierta la aplicación hasta que terminen. Se limita cada archivo a 350 MB. Las descargas no se exportan en las copias.
- Letras de LRCLIB o archivos LRC elegidos por el usuario, sincronización por línea, salto al tocar una línea y ajuste del desfase. No hay traducción automática.
- Ecualizador de cinco controles, perfiles, graves y virtualización según el dispositivo. Estadísticas de escucha locales por mes o año, calculadas en intervalos de cinco segundos.
- Cuatro estilos de reproducción, seis acentos, tres tipografías, avatar editable, redondeo de carátulas, navegación flotante y controles de velocidad de animación y desenfoque.
- El minirreproductor se amplía hasta la portada. Los avisos de búsqueda y reproducción omiten el proveedor y los datos técnicos. El reproductor conserva el nombre de la canción y el artista.
- Reintentos automáticos con otra variante de la misma grabación cuando está disponible, renovación del enlace y caché temporal de 96 MiB. La precarga del siguiente tema se limita a 384 KiB en redes sin medición y respeta el ahorro de datos.

## Importar una lista

En **Biblioteca → Importar lista** puedes pegar un enlace de YouTube, SoundCloud o Bandcamp. Cuando aparezcan las pistas, pulsa **Guardar lista**. Las colecciones grandes pueden quedar limitadas a las primeras páginas.

Para traer datos de otros reproductores, utiliza un archivo CSV exportado que contenga título y artista. El lector reconoce comas, punto y coma o tabulaciones, nombres de columna en español o inglés y campos entre comillas.

```csv
Track Name,Artist Name(s),Playlist Name
Órbita violeta,Luma Norte,Viaje
Marea baja,Isla Cero,Viaje
```

Primero se buscan coincidencias locales. El botón de búsqueda en línea envía únicamente títulos y artistas al proveedor elegido, en lotes de hasta 50. Revisa las coincidencias antes de guardar. El CSV no inicia sesión en ningún servicio.

## Compilar

Usa JDK 21, Android SDK 37 y Build Tools 36.0.0. Se incluye el wrapper de Gradle 9.7.1. Android Studio puede crear el archivo local.properties o puedes configurar ANDROID_HOME. La primera compilación requiere acceso a Google Maven, Maven Central y JitPack.

```sh
git clone https://github.com/Box-Hibi/NyxBox.git
cd NyxBox
./gradlew :app:assembleDebug
```

En Windows ejecuta `gradlew.bat :app:assembleDebug`. El instalador se genera en `app/build/outputs/apk/debug/app-debug.apk`. El mínimo declarado es Android 8.0 (API 26). Usa una versión actualizada de Android System WebView. La firma de prueba pertenece al equipo de compilación. Si cambias la clave de firma, Android exigirá desinstalar la versión anterior para instalar otra con el mismo identificador. Exporta tu biblioteca antes.

## Arquitectura

| Componente | Responsabilidad |
| --- | --- |
| MainActivity | WebView con recursos locales, selector de documentos, gestión de ventanas, mensajes entre interfaz y servicio y superficie de vídeo. |
| Deck | Servicio Media3, ExoPlayer, cola, sesión, efectos, descargas en serie y registro de escucha. |
| Catalog | Búsqueda de metadatos, resolución temporal de transmisiones y consulta de letras. |
| Vault | Archivos elegidos con el selector de Android, arte local, descargas y síntesis de instrumentales WAV. |
| NowWidget | Mandos de reproducción desde la pantalla de inicio de Android. |
| assets | Interfaz en HTML, CSS y JavaScript. Incluye portadas WebP originales y gráficos SVG generados en el dispositivo. |

## Datos y créditos

NyxBox no necesita una cuenta propia. Usa el estado de la conexión para limitar la precarga. La caché es temporal y las descargas son independientes. Al buscar o reproducir en línea se contacta al proveedor elegido y a sus servidores de contenido. Las carátulas remotas también requieren conexión. La consulta de letras comparte con LRCLIB el título, el artista y la duración. Las copias JSON pueden contener rutas de documentos, datos de la biblioteca y letras. Guárdalas en un lugar privado. No se incluyen claves de servicios ni de firma en este repositorio.

Diseño y código de NyxBox desarrollados de forma independiente. La navegación se inspira en [Mochy Music](https://github.com/realidkroo/Mochy-Music) de realidkroo. La app utiliza [AndroidX Media3](https://github.com/androidx/media), [NewPipe Extractor](https://github.com/TeamNewPipe/NewPipeExtractor/tree/v0.27.1) y [LRCLIB](https://lrclib.net/). No hay afiliación con estos proyectos ni con las plataformas musicales. Respeta las condiciones de cada proveedor y los permisos de los titulares de la música.

El código se distribuye bajo la licencia GNU GPL v3 incluida en el repositorio. Las dependencias conservan sus respectivas licencias.
