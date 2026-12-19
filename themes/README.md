# Temas de NyxBox

1. En **Perfil → Comunidad → Compartir mi tema** exporta el archivo JSON. Puedes enviarlo por [Discord](https://discord.gg/4eFGkYukW4) para probarlo con otras personas.
2. Cambia el campo `name` por un nombre corto y añade el objeto al arreglo `themes` de [catalog.json](catalog.json) mediante una propuesta de cambios en GitHub.
3. Tras revisar y fusionar el cambio en main, vuelve a abrir la galería. Si falla la red, se muestran los cuatro temas incluidos en la aplicación.

Ejemplo de archivo individual

```json
{
  "format": "nyx-theme-1",
  "name": "Órbita",
  "theme": "#a897ff",
  "style": "immersive",
  "lineStyle": "wave",
  "shape": "glass",
  "backdrop": "art"
}
```

| Campo | Valores admitidos |
| --- | --- |
| format | nyx-theme-1 |
| name | Hasta 60 caracteres |
| theme | Color hexadecimal #RRGGBB |
| style | immersive, classic, vinyl, poster, disc, compact |
| shape | plain, circle, pill, glass, squircle, halo |
| lineStyle | solid, thin, bars, wave, light, steps |
| backdrop | art, tint, black |

La app lee como máximo los primeros 60 temas. Solo se aplican los campos de diseño admitidos. No subas respaldos de biblioteca, credenciales, scripts ni datos personales. Para sugerir una mejora que requiera código, abre una propuesta aparte.
