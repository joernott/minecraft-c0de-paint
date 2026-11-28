```json
{
  "title": "LOAD_CANVAS",
  "icon": "minecraft:paper",
  "category": "canvas_files",
  "ordinal": 2
}
```

Liest eine Leinwand aus einer Datei. Eine Datei, die keine Leinwanddatei ist, löst SCHEMATIC\_INVALID aus, mit der falschen Reihe oder dem falschen Eintrag in der Meldung\; ein Voxel außerhalb der Grenzen einer Leinwand löst CANVAS\_LIMIT aus.

**Parameter und Ergebnisse**

- `file` STRING: der Name der Datei
- Ergebnis `result` TYPE c0de\_paint/cpaint/CANVAS: die Leinwand

**Beispiel**

```c0de
CALL c0de_paint/cpaint/LOAD_CANVAS
  PARAMETER file "plans/house" ;
  RESULT result house
```
