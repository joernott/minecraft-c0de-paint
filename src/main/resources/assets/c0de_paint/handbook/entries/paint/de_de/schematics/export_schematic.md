```json
{
  "title": "EXPORT_SCHEMATIC",
  "icon": "c0de:call_block",
  "category": "schematics",
  "ordinal": 4
}
```

Schreibt eine Leinwand als Schematic in den Ordner `schematics`, damit Litematica, Create oder Axiom sie setzen können. Die Endung des Namens bestimmt das Format: `.litematic`, `.nbt` oder `.bp`. Die kleinste Ecke der Leinwand wird die Ecke der Schematic. Ungesetzte Voxel bleiben leer, beim Setzen der Schematic bleiben dort also die Blöcke der Welt\; Luft wird als Luft geschrieben und entfernt Blöcke. Die Blöcke behalten ihre Zustände und Daten, und die Datei hat die Datenversion des Servers, so dass neuere Minecraft-Versionen sie aktualisieren. Blueprints von Axiom bekommen ein graues Bild\; Axiom zeichnet ein neues, wenn man den Blueprint wieder speichert. Die Konstruktionsblöcke von Minecraft laden nur Strukturen bis 48 Blöcke auf jeder Achse\; Create und die anderen Mods bauen größere.

Eine vorhandene Datei wird nur mit `overwrite` TRUE ersetzt (SCHEMATIC\_EXISTS). Eine leere Leinwand löst CANVAS\_EMPTY aus, eine Datei, die größer als `maxSchematicSize` wäre, SCHEMATIC\_TOO\_LARGE. Der Client des Spielers muss das Schreiben erlauben (`allowSchematicWrites`).

**Parameter und Ergebnisse**

- `canvas` TYPE c0de\_paint/cpaint/CANVAS: die Leinwand
- `file` STRING: der Name der Schematic
- `overwrite` BOOLEAN: eine vorhandene Datei ersetzen (optional, Vorgabe FALSE)

**Beispiel**

```c0de
CALL c0de_paint/schematics/EXPORT_SCHEMATIC
  PARAMETER canvas copy ;
  PARAMETER file "copies/town_hall.litematic" ;
  PARAMETER overwrite TRUE ;
```
