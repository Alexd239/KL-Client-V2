# KL Client 0.7.0 (Minecraft 26.3, Fabric)

1. Crea un repositorio en GitHub y sube TODO el contenido del zip (descomprimido) a la raiz.
2. Comprueba que exista .github/workflows/build.yml. La subida web a veces omite carpetas
   que empiezan con punto: en ese caso usa "Add file > Create new file", escribe esa ruta y pega el contenido.
3. Pestaña Actions > build > descarga el artefacto KLClient.
4. Copia el .jar (no el -sources) a la carpeta mods, junto a Fabric API para 26.3.

En el juego: TAB abre la interfaz. Si tambien aparece la lista de jugadores,
cambia su tecla en Opciones > Controles.

## Opcionales (en .minecraft/config/klclient.json, con el juego cerrado)
"discord_app_id": "TU_ID"   "translator_url": "https://TU-SERVIDOR/translate"   "translator_key": ""
El traductor envia los mensajes del chat a ese servidor.
