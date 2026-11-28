```json
{
  "title": "SAVE_CANVAS",
  "icon": "minecraft:paper",
  "category": "canvas_files",
  "ordinal": 1
}
```

Writes the canvas into a file. A file that exists is only replaced with `overwrite` TRUE, otherwise SCHEMATIC\_EXISTS. The client of the player must allow writing (`allowSchematicWrites`, otherwise SCHEMATICS\_DISABLED). A file larger than `maxSchematicSize` raises SCHEMATIC\_TOO\_LARGE.

**Parameters and results**

- `canvas` TYPE c0de\_paint/cpaint/CANVAS: the canvas
- `file` STRING: the name of the file
- `overwrite` BOOLEAN: replace a file that exists (optional, default FALSE)

**Example**

```c0de
CALL c0de_paint/cpaint/SAVE_CANVAS
  PARAMETER canvas house ;
  PARAMETER file "plans/house" ;
```
