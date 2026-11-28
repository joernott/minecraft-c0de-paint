```json
{
  "title": "Das Dateiformat",
  "icon": "minecraft:paper",
  "category": "canvas_files",
  "ordinal": 0
}
```

Die Dateien sind YAML, Text, den man in einem Editor lesen und ändern kann:

```yaml
format: c0de_paint canvas
version: 1
palette:
  - "minecraft:stone_bricks"
  - "minecraft:oak_stairs[facing=east,half=bottom]"
rows:
  - "0 0 0: 0*5 1"
  - "0 1 0: 0 _*3 0"
```

`palette` listet die Blöcke, nummeriert ab 0, als Text wie bei /setblock, mit Zuständen und Daten\; eine ID ohne Namensraum gehört zu `minecraft`. Jeder Eintrag von `rows` ist eine Reihe von Voxeln entlang der x-Achse: Sie beginnt beim Voxel `x y z:`, dann folgt ein Eintrag je Voxel, die Nummer eines Blocks der Palette oder `_` für ein ungesetztes Voxel, und `*n` wiederholt einen Eintrag n-mal. Zeilen, die mit `#` beginnen, sind Kommentare.
