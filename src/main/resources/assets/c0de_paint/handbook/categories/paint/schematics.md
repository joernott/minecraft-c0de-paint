```json
{
  "title": "Schematics",
  "icon": "c0de:call_block",
  "ordinal": 7
}
```

The library c0de\_paint/schematics reads the schematics that players save with Litematica (`.litematic`), Create (`.nbt`, the structure files of Minecraft) and Axiom (`.bp`, its blueprints) into canvases, and writes canvases as schematics (EXPORT\_SCHEMATIC). A program includes it with INCLUDE c0de\_paint/schematics, and c0de\_paint/cpaint for the canvases.

**Where the files are.** The mods save schematics in the folder `schematics` of the game folder of the player (Axiom keeps its blueprints in a folder of its own\; copy them into `schematics`). On a server, that folder is on the computer of the player, so the **client of the player who runs the process** reads the file and sends it to the server\; the process waits on its CALL line meanwhile. EXPORT\_SCHEMATIC goes the other way: the server sends the file, and the client saves it. The player must be online and have c0de paint installed (CLIENT\_UNAVAILABLE). Every player decides on their own computer whether their client reads and writes files: `allowSchematics` and `allowSchematicWrites` in `config/c0de_paint-client.properties` (both default true\; with false, SCHEMATICS\_DISABLED). In single player, server and client are the same computer.

**Names.** A file is a plain name in the folder `schematics` itself, like "keep.litematic"\; subfolders aren't used. Names with `/`, `\` or `:` or other characters that file names can't have (`* ? " < > |`), names that start or end with a dot or a space, names that Windows reserves for devices (like "CON.nbt") and names with hidden characters raise INVALID\_ARGUMENT. Files that are links aren't read, written or listed. So no name reaches a file outside of the folder.

**What a schematic becomes.** The blocks with their states and the data of their block entities (the text of signs, the items of chests, the settings of machines), the minimum corner at voxel 0,0,0\; the regions of a `.litematic` keep their places to each other. Air stays not set. A blueprint of Axiom is stored in sections of 16×16×16\; its blocks keep their places to each other, and the minimum corner of its blocks becomes 0,0,0. Entities (item frames, armor stands) are left out and counted. Schematics of older Minecraft versions are upgraded like Minecraft upgrades its worlds, so renamed blocks come out with their new names\; files from before Minecraft 1.13 aren't read. A schematic larger than a canvas (canvasMin, canvasMax\; with the defaults 256 blocks on every axis, from 0 to 255) raises SCHEMATIC\_TOO\_LARGE, a file larger than `maxSchematicSize` too.

**Replacing blocks.** Every function takes the optional parameter `replace`, a HASH STRING from block to block, applied while the file is read. A key is an id like "create:andesite\_casing" or an id with states like "oak\_stairs\[half=top\]"\; the key with the most matching states wins. The new block keeps the states of the old one that it also has, so stairs keep their direction, and the data unless the new block has data of its own. The value "" leaves the voxels not set.
