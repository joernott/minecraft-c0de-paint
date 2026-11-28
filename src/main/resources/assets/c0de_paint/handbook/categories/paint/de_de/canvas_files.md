```json
{
  "title": "Leinwanddateien",
  "icon": "minecraft:paper",
  "ordinal": 6
}
```

SAVE\_CANVAS schreibt eine Leinwand in eine Datei, und LOAD\_CANVAS liest sie wieder, so kann ein Programm einen Plan aufheben und später oder an einem anderen Ort bauen. Die Dateien haben die Endung `.canvas` und liegen wie die Schematics im Ordner `schematics`\; sie gehen auf demselben Weg zum Client des Spielers, der den Prozess ausführt, und kommen von dort (siehe Schematics: wo die Dateien liegen, und Namen). Ein Name ohne `.canvas` bekommt die Endung: "plans/house" ist "plans/house.canvas". Eine Leinwand kommt so zurück, wie sie gespeichert wurde: die Koordinaten ihrer Voxel, ihre Blöcke, Zustände und Daten.

Die Fehler der Dateien sind Konstanten beider Bibliotheken, c0de\_paint/cpaint/SCHEMATIC\_NOT\_FOUND ist also dasselbe wie c0de\_paint/schematics/SCHEMATIC\_NOT\_FOUND.
