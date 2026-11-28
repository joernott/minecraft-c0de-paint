```json
{
  "title": "Eine Kopie eines Gebäudes aufheben",
  "icon": "c0de:program_block",
  "category": "examples",
  "ordinal": 1
}
```

Kopiert ein Gebäude in eine Leinwand, hebt es als Leinwanddatei und als Schematic für Litematica auf und baut die Kopie aus der Datei an einem anderen Ort.

```c0de
PROGRAM keep_copy
NOOP
INCLUDE c0de/minecraft
INCLUDE c0de_paint/cpaint
INCLUDE c0de_paint/schematics
NOOP
FUNCTION main
  PARAMETER from STRUCT c0de/minecraft/POSITION
  PARAMETER to STRUCT c0de/minecraft/POSITION
  PARAMETER there STRUCT c0de/minecraft/POSITION
BEGIN
  VARIABLE copy TYPE c0de_paint/cpaint/CANVAS
  VARIABLE plan TYPE c0de_paint/cpaint/CANVAS
  CALL c0de_paint/cpaint/CANVAS_FROM_WORLD
    PARAMETER from from ;
    PARAMETER to to ;
    RESULT result copy
  CALL c0de_paint/cpaint/SAVE_CANVAS
    PARAMETER canvas copy ;
    PARAMETER file "copies/building" ;
    PARAMETER overwrite TRUE ;
  CALL c0de_paint/schematics/EXPORT_SCHEMATIC
    PARAMETER canvas copy ;
    PARAMETER file "copies/building.litematic" ;
    PARAMETER overwrite TRUE ;
  CALL c0de_paint/cpaint/LOAD_CANVAS
    PARAMETER file "copies/building" ;
    RESULT result plan
  CALL c0de_paint/cpaint/RENDER_CANVAS
    PARAMETER canvas plan ;
    PARAMETER position there ;
END FUNCTION
```
