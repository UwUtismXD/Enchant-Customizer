# Enchant Customizer

Fabric mod for Minecraft 26.1.2. Press **K** in a world to open the menu. It lists every enchantment, including modded and datapack ones.

**Rules** (apply to everyone in the world)
- Max level (1-255) and which enchantments conflict.
- With [Enchanting Infuser](https://modrinth.com/mod/enchanting-infuser): whether each infuser offers an enchantment. Shift-click a button to apply it to everything in the searched list.
- Editing needs operator, or being the owner of the singleplayer/LAN world. On multiplayer the server needs this mod too.
- Saved in `config/enchant-customizer.json`.

**Look** (only you see it, works on any server)
- Name colour, bold, italic, underlined, strikethrough, scrambled.
- Descriptions. [Enchantment Descriptions](https://modrinth.com/mod/enchantment-descriptions) provides the default text; without it you can still write your own.
- Hold **Left Alt** over an item and scroll to read one description at a time. Can be turned off, and the key can be changed in Controls.
- Saved in `config/enchant-customizer-client.json`.

Needs Fabric API.

## Building

`gradlew build` puts the jar in `build/libs`. `gradlew runClient` starts a test game.

## License

[MIT](LICENSE)
