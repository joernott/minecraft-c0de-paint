```json
{
  "title": "SAVE_CANVAS",
  "icon": "minecraft:paper",
  "category": "canvas_files",
  "ordinal": 1
}
```

Schreibt die Leinwand in eine Datei. Eine vorhandene Datei wird nur mit `overwrite` TRUE ersetzt, sonst SCHEMATIC\_EXISTS. Der Client des Spielers muss das Schreiben erlauben (`allowSchematicWrites`, sonst SCHEMATICS\_DISABLED). Eine Datei, die größer als `maxSchematicSize` wäre, löst SCHEMATIC\_TOO\_LARGE aus.

**Parameter und Ergebnisse**

- `canvas` TYPE c0de\_paint/cpaint/CANVAS: die Leinwand
- `file` STRING: der Name der Datei
- `overwrite` BOOLEAN: eine vorhandene Datei ersetzen (optional, Vorgabe FALSE)

**Beispiel**

```c0de
CALL c0de_paint/cpaint/SAVE_CANVAS
  PARAMETER canvas house ;
  PARAMETER file "plans/house" ;
```
