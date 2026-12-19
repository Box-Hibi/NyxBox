# Comunidad y Discord

La invitación del servidor y el catálogo de GitHub están en Community.java. El envío abre una hoja de compartir de Android con permiso temporal de lectura. El usuario elige el chat y confirma el envío. Un archivo de playlist contiene enlaces públicos y metadatos, hasta 1 000 pistas al importar y 500 000 bytes al exportar. No transfiere audio, archivos privados ni el historial.

## Perfil opcional

La APK de prueba deja vacío `discord_client_id` en `app/src/main/res/values/discord.xml`. Para probar la vinculación registra la aplicación en el [portal de Discord](https://discord.com/developers/applications), configura el cliente público con la redirección `io.github.boxhibi.nyxbox://discord/callback` y coloca su Application ID público en ese recurso antes de compilar. Revisa la compatibilidad de la redirección en el portal. El flujo solicita identify con PKCE. El código almacena el nombre visible en el dispositivo y descarta el token después de consultar el perfil. Desvincular borra las preferencias locales. No hay cuenta obligatoria ni servidor de NyxBox.

## Actividad de reproducción

El puente experimental `app/src/main/cpp/presence.cpp` está separado de la compilación normal. Para habilitarlo falta integrar y enlazar Discord Social SDK para Android con su inicialización de plataforma, empaquetar el SDK y libnyxdiscord.so y verificar el resultado de las llamadas en dispositivo. El ID por sí solo no activa la presencia. El servicio intenta publicar título y artista únicamente con la opción activada y reproducción en curso. Comprueba el borrado al pausar y desvincular antes de distribuir. No se usan tokens personales de Discord ni automatización de una cuenta de usuario.

## Avisos de temas

El flujo de GitHub Actions observa propuestas de cambios al catálogo aprobadas y fusionadas en main. Para activarlo crea un webhook en el canal de anuncios y guarda su URL en el secreto de Actions `DISCORD_WEBHOOK_URL` del repositorio. Mantenla fuera del código, de la APK y de los chats. Sin ese secreto el flujo omite el envío. El texto es fijo, no incluye contenido de archivos de terceros y no menciona usuarios.
