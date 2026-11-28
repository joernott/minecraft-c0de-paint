```json
{
  "title": "LOAD_CANVAS",
  "icon": "minecraft:paper",
  "category": "canvas_files",
  "ordinal": 2
}
```

Reads a canvas from a file. A file that isn't a canvas file raises SCHEMATIC\_INVALID, with the row or entry that is wrong in the message\; a voxel outside the limits of a canvas raises CANVAS\_LIMIT.

**Parameters and results**

- `file` STRING: the name of the file
- result `result` TYPE c0de\_paint/cpaint/CANVAS: the canvas

**Example**

```c0de
CALL c0de_paint/cpaint/LOAD_CANVAS
  PARAMETER file "plans/house" ;
  RESULT result house
```
