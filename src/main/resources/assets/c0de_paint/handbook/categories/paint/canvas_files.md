```json
{
  "title": "Canvas files",
  "icon": "minecraft:paper",
  "ordinal": 6
}
```

SAVE\_CANVAS writes a canvas into a file and LOAD\_CANVAS reads it again, so a program can keep a plan and build it later or somewhere else. The files have the extension `.canvas` and lie in the folder `schematics` like the schematics\; they go to and come from the client of the player who runs the process in the same way (see Schematics: where the files are, and names). A name without `.canvas` gets it: "plans/house" is "plans/house.canvas". A canvas comes back as it was saved: the coordinates of its voxels, their blocks, states and data.

Errors of the files are constants of both libraries, so c0de\_paint/cpaint/SCHEMATIC\_NOT\_FOUND is the same as c0de\_paint/schematics/SCHEMATIC\_NOT\_FOUND.
