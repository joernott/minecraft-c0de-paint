# Implementation plan

This plan implements the [c0de paint concept](concept.md) in sprints. Each sprint has a goal, numbered tasks and a result that can be demonstrated. The rules are the same as in [c0de](https://github.com/joernott/minecraft-c0de/blob/main/docs/implementation_plan.md) and [c0de net](https://github.com/joernott/minecraft-c0de-net/blob/main/docs/implementation_plan.md).

## Principles

- **The same versions as c0de from the start.** Every sprint delivers all nodes of c0de: 1.21.1, 1.21.11, 26.1.2, 26.2 and 26.3, each for Fabric and NeoForge. The build (Stonecutter, Loom, ModDevGradle) is taken over from c0de net.
- **Plain Java where possible.** The module `core` contains everything that doesn't need Minecraft:
  - the canvas and the styles;
  - the drawing functions and the transformations;
  - the plan of a rendering.

  It is developed test-first with JUnit.
- **Thin Minecraft layer.** The mod registers the library, reads inventories and the world, places and mines blocks, and turns block states.
- **Every sprint ends with a working mod.** CI is green on all nodes.

## Branching and commits

- `sprint-0` contains the concept and this plan and shares its commit with `main`.
- Every sprint n gets a branch `sprint-n`, created from the tip of `sprint-(n-1)`. It contains exactly the commits of that sprint.
- Commit messages start with the task they close: `Task 3.2: Store canvases in sections with a palette`.
- At the end of a sprint, the branch is merged into `main` once CI is green.
- Every prompt is logged in [zz_prompts.md](zz_prompts.md).

## Tracking

- Completed tasks are marked with ✅ in the column "Done" of their sprint table. A sprint is marked as done in the sprint overview when all of its tasks are done.
- If an additional task turns out to be necessary to complete a task, it is added below that task with the next level number: an additional task for 1.1 becomes 1.1.1.

## Definition of done

A task is done when
- the code works on all nodes;
- unit tests (`core`) or GameTests (mod) cover the behavior described in the concept, including the error cases;
- CI is green;
- the concept is updated if the implementation required a decision that the concept doesn't cover yet.

## Sprint overview

| Sprint | Goal | Result | Done |
|---|---|---|:---:|
| 0 | Concept and plan | Concept, review and implementation plan | ✅ |
| 1 | Library types in c0de | c0de 0.7.0: libraries can define types of their own (sprint 19 of c0de) |✅ |
| 2 | Project skeleton | The mod loads on all nodes with c0de 0.7.0; programs can include `c0de_paint/cpaint`; CI and VM are ready |✅ |
| 3 | Canvas and styles | Programs declare canvases and styles, set and read voxels, and merge canvases |✅ |
| 4 | 2D shapes | Lines, rectangles, polygons, ellipses and arcs in any plane |✅ |
| 5 | Bodies | Boxes, ellipsoids, cylinders, cones, pyramids and the Platonic solids |✅ |
| 6 | Transformations | Scaling, rotating and mirroring, with block states, spread over several ticks |✅ |
| 7 | Rendering | RENDER_CANVAS puts canvases into the world; canvases are copied from the world |✅ |
| 8 | Documentation and release 0.1.0 | Handbook in English and German, runner library, release, c0de.at |  |
| 9 | Schematics and release 0.2.0 | The issues found for c0de.at are fixed; BLOCK carries block entity data; the library `c0de_paint/schematics` reads Litematica, Create and Axiom schematics, lists their items and the blocks the server lacks, and exports canvases; canvas files (SAVE_CANVAS, LOAD_CANVAS) | ✅ |
| 10 | Memory and c0de 0.7.3 | The memory of the mod is measured (0.5 MB of a NeoForge server, nothing to gain); c0de paint is built and tested against c0de 0.7.3, whose runner names the errors of the library | ✅ |
| 11 | c0de 0.7.4 (0.2.1) | Built and tested against c0de 0.7.4 and released as 0.2.1 | ✅ |

## Sprint 0: Concept and plan

| Task | Description | Done |
|---|---|:---:|
| 0.1 | Concept: types, styles, drawing functions, canvas operations, rendering, configuration, changes to c0de. | ✅ |
| 0.2 | Review of the concept with the user in two rounds ([concept_review.md](concept_review.md)). | ✅ |
| 0.3 | Implementation plan; sprint 19 of c0de for the library types. | ✅ |

## Sprint 1: Library types in c0de

**Goal:** c0de can do everything that c0de paint needs from it. The work is done in the repository of c0de as its sprint 19 and released as c0de 0.7.0; this sprint only tracks it.

| Task | Description | Done |
|---|---|:---:|
| 1.1 | Sprint 19 of c0de is done, and c0de 0.7.0 is released: library types, their saving with the cursor, functions of other mods that wait for several ticks   Done on 2026-11-21: c0de 0.7.0 is released on GitHub, Modrinth and CurseForge. | ✅ |

## Sprint 2: Project skeleton

**Goal:** the empty mod builds, loads and is tested on all nodes, like c0de net.

| Task | Description | Done |
|---|---|:---:|
| 2.1 | **Build taken over from c0de net:**<ul><li>Stonecutter with the ten nodes;</li><li>the `core` module;</li><li>the Gradle wrapper;</li><li>Spotless and the whitespace check;</li><li>`.gitignore` and `.gitattributes`;</li><li>license BSD 3-Clause.</li></ul>   Done on 2026-11-21: copied from c0de net without HTTP, mail, client and runner; the release workflows follow with the first release (8.3). | ✅ |
| 2.2 | **c0de as a dependency:**<ul><li>For every node, from the Modrinth Maven repository.</li><li>Built and tested with `deps.c0de`.</li><li>Required as `>= deps.c0de_min` and `< the next major version` in `fabric.mod.json` and `neoforge.mods.toml`.</li></ul>   Done on 2026-11-21: from the GitHub releases of c0de, as in c0de net (c0de is not on the Modrinth Maven repository); `deps.c0de` 0.7.0, required `>=0.7.0 <1.0.0`. | ✅ |
| 2.3 | **Entry points:**<ul><li>Mod entry points for Fabric and NeoForge.</li><li>The library `c0de_paint/cpaint` is registered with the types CANVAS and STYLE and the structs POINT and BLOCK.</li><li>The configuration `config/c0de_paint.properties` with its four settings.</li></ul>   Done on 2026-11-21: decided that `core` contains the library itself, compiled against the interpreter of c0de (its runner jar), so programs with the library run in the unit tests; what needs the world becomes an interface of `core`. The canvas storage of 3.2 came with the type CANVAS. Five settings (with `canvasVoxelsPerTick`). | ✅ |
| 2.4 | **GameTests on every node:**<ul><li>The library is registered.</li><li>A program with `INCLUDE c0de_paint/cpaint` and `VARIABLE c TYPE c0de_paint/cpaint/CANVAS` is valid.</li></ul>   Done on 2026-11-21: `libraryIsRegistered` and `programsIncludeTheLibrary` pass on all ten nodes on the VM. | ✅ |
| 2.5 | **CI and VM:**<ul><li>GitHub Actions: checks, unit tests (Linux and Windows), build and GameTests per node.</li><li>Dependabot.</li><li>A clone on the VM builds and tests all nodes.</li><li>`docs/development_environment.md`.</li></ul>   On 2026-11-21: workflow `build.yml` without the handbook, runner and client jobs; Dependabot; the clone on the VM builds and tests all nodes; `docs/development_environment.md`. The first CI run (of sprint-8, which contains all sprints) was green on 2026-11-22. | ✅ |

## Sprint 3: Canvas and styles

**Goal:** programs can declare canvases and styles, set and read single voxels, and combine canvases.

| Task | Description | Done |
|---|---|:---:|
| 3.1 | POINT and BLOCK; the errors of the library (CANVAS_LIMIT, CANVAS_EMPTY, NOT_A_PLANE and invalid arguments) as constants with messages.   Done on 2026-11-21: conversions in `Args`; the errors in `PaintError` (CANVAS_LIMIT 1100, CANVAS_EMPTY 1101, NOT_A_PLANE 1102, from 1100 on because c0de net uses 1000 to 1099) as constants. | ✅ |
| 3.2 | **The canvas in `core`:**<ul><li>Voxels in sections of 16³, each with a palette of blocks; only sections with content take memory.</li><li>Copies are copy on write.</li><li>The bounds.</li><li>The limits from the configuration (CANVAS_LIMIT draws nothing).</li><li>Comparison, the text for PRINT and the debugger.</li><li>Compact saving with the cursor; a canvas survives a server restart.</li></ul>   Done on 2026-11-21: `Canvas` with sections, palettes, copy on write, bounds, `Limits`, text, equality and saving as compressed Base64; unit tests `CanvasTest`, saving with the cursor in `CanvasFunctionsTest`. | ✅ |
| 3.3 | **Styles:**<ul><li>STYLE_NONE, STYLE_EMPTY, STYLE_SOLID and STYLE_RANDOM.</li><li>Weights of 1 or more.</li><li>Random numbers from the process, so a fixed seed gives the same drawing.</li></ul>   Done on 2026-11-21: STYLE_NONE and STYLE_EMPTY are functions without parameters (c0de has no constants of library types); ids without namespace get `minecraft:`. | ✅ |
| 3.4 | **STYLE_GRADIENT:**<ul><li>`axes`, `from` and `to`.</li><li>The shares of the weights; the examples 5/3/2 and 10/6/4 of the concept are unit tests.</li><li>The last block beyond the end.</li><li>`fuzzy` 0 to 3.</li></ul>   Done on 2026-11-21: without `to`, the length is measured to the farthest voxel of the part; the examples are unit tests (`StyleTest`). | ✅ |
| 3.5 | STYLE_PATTERN: the pattern repeated along all axes, aligned at `from`, gaps not drawn.   Done on 2026-11-21: the style keeps a copy of the pattern. | ✅ |
| 3.6 | **Canvas functions:**<ul><li>DRAW_BLOCK.</li><li>CANVAS_COUNT, CANVAS_MIN, CANVAS_MAX, CANVAS_GET.</li><li>CANVAS_CLEAR, CANVAS_CROP, CANVAS_MOVE, CANVAS_REPLACE.</li><li>CANVAS_MERGE: one canvas or an array, the modes OVERWRITE and KEEP, the offset.</li><li>CANVAS_MATERIALS.</li></ul>   Done on 2026-11-21: `CanvasFunctionsTest`; CANVAS_REPLACE and CANVAS_MATERIALS ignore the states of blocks. | ✅ |
| 3.7 | INVENTORY_BLOCKS in the mod: slot order, counts as weights, a block in several slots listed once, items that aren't blocks ignored. GameTests with chests.   Done on 2026-11-21: through the interface `PaintWorld` of `core`, implemented by `MinecraftWorld`; GameTest `inventoryBlocksFollowTheSlots` on all ten nodes on the VM. | ✅ |

## Sprint 4: 2D shapes

**Goal:** lines and flat shapes can be drawn in any plane.

| Task | Description | Done |
|---|---|:---:|
| 4.1 | **Rasterization in `core`:**<ul><li>3D lines that connect through edges and corners.</li><li>A voxel belongs to a shape when its center is inside.</li><li>Lines and faces one voxel thick.</li><li>Planes from three points (NOT_A_PLANE).</li><li>The fallback of STYLE_NONE inward (line → face → inside).</li></ul>   Done on 2026-11-21: `Raster` (lines, planes, flat regions column by column along the steepest axis of the plane, bodies, surfaces) and `Painter` (inside, faces, lines in this order; limits checked before the first voxel). Unit tests `ShapesTest`. | ✅ |
| 4.2 | DRAW_LINE and DRAW_RECTANGLE.   Done on 2026-11-21: `c` only gives the distance of the second side. | ✅ |
| 4.3 | DRAW_POLYGON: closed automatically, the plane from the first three points not on one line, other points projected onto it.   Done on 2026-11-21. | ✅ |
| 4.4 | DRAW_ELLIPSE and DRAW_ARC: semi-axes from points, angles in degrees, the pie slice of the fill style. Tests with tilted planes (such as a circle tilted by 10°).   Done on 2026-11-21: the angles of DRAW_ARC are those of the parameter of the ellipse, so the pie slice ends on the arc; the line of an arc is the curve only. A circle tilted by about 10° is a unit test. | ✅ |

## Sprint 5: Bodies

**Goal:** all bodies of the concept can be drawn.

| Task | Description | Done |
|---|---|:---:|
| 5.1 | DRAW_BOX with edges, sides and inside.   Done on 2026-11-21: the faces are the voxels of the body with a neighbour outside through a face (`Raster.surface`). | ✅ |
| 5.2 | DRAW_ELLIPSOID with face and inside.   Done on 2026-11-21: a radius of 0 makes the ellipsoid flat on that axis. | ✅ |
| 5.3 | DRAW_CYLINDER and DRAW_CONE: the six directions, rims as lines.   Done on 2026-11-21: a cylinder has h layers (0 to h−1), the tip of a cone lies at h; the rims are the outlines of the end layers. | ✅ |
| 5.4 | DRAW_PYRAMID with a square base.   Done on 2026-11-21. | ✅ |
| 5.5 | DRAW_TETRAHEDRON, DRAW_OCTAHEDRON, DRAW_DODECAHEDRON and DRAW_ICOSAHEDRON: corners at the distance r, fixed orientations (pictures for the handbook).   Done on 2026-11-21: the faces are found as the planes through three corners that have all corners on one side; the orientations are the classic ones (tetrahedron in alternate corners of a cube, octahedron on the axes, icosahedron and dodecahedron with the golden ratio). The pictures follow with the handbook (8.1). | ✅ |

## Sprint 6: Transformations

**Goal:** canvases can be scaled, rotated and mirrored without stalling the server.

| Task | Description | Done |
|---|---|:---:|
| 6.1 | CANVAS_SCALE: percentages of 1 or more, around `center`, nearest voxel.   Done on 2026-11-21: every voxel of the box of the result takes the nearest voxel of the source; the result is built in a canvas of its own, so an error (CANVAS_LIMIT) leaves the canvas unchanged. | ✅ |
| 6.2 | CANVAS_ROTATE: any angle about x, y or z, every target voxel takes the nearest source voxel (no holes, no doubled voxels).   Done on 2026-11-21: right-hand rule (+90° about y turns east to north); exact for multiples of 90°; a filled square turned by 30° has no holes (unit test). | ✅ |
| 6.3 | CANVAS_MIRROR at a plane, by default at the middle of the bounds.   Done on 2026-11-21: `position` may be FLOAT, e.g. 4.5 for the plane between two voxels. | ✅ |
| 6.4 | **Block states in the mod:**<ul><li>When rotating: `facing`, `axis`, `rotation` and the shapes of stairs and rails, rounded to 90° (16 steps for `rotation`).</li><li>When mirroring: the same states, and door hinges.</li><li>A state the block can't take stays unchanged.</li><li>GameTests with stairs, logs and doors.</li></ul>   Done on 2026-11-21: the new states are computed in `core` (`BlockStates`, also `half`, the `type` of slabs and the sides of fences); the mod checks them against the state definition of the block (`MinecraftWorld.valid`). GameTest `statesTurnAndMirror` on all ten nodes on the VM. | ✅ |
| 6.5 | Canvas operations and drawing functions process at most `canvasVoxelsPerTick` voxels per tick; the process waits for the rest. A GameTest with a large canvas checks that the ticks stay within the budget.   Done on 2026-11-21: `Job` with `call.state()`; the drawing functions and the three transformations; the other canvas operations work in one tick (decision, in the concept). Checked by the unit test `largeDrawingsAreSpreadOverSeveralTicks` instead of a GameTest: it counts the steps of the cursor. | ✅ |

## Sprint 7: Rendering

**Goal:** canvases come into the world and out of it.

| Task | Description | Done |
|---|---|:---:|
| 7.1 | **The plan of a rendering in `core`:**<ul><li>Bottom to top, layer by layer.</li><li>Blocks hanging on others after the other blocks of their layer.</li><li>Voxels already in place are skipped.</li><li>The needs in blocks and tools.</li></ul>   Done on 2026-11-21: `RenderPlan` in `core`; which blocks hang (torches, ladders, buttons and levers, signs, tripwire hooks, vines, cocoa) is decided by the mod. Unit test `RenderPlanTest`. | ✅ |
| 7.2 | **The checks before the first block:**<ul><li>Rights, as in PLACE_BLOCK and MINE_BLOCK (PERMISSION_DENIED).</li><li>Protected places: sheets, spawn protection, unbreakable blocks.</li><li>Loaded chunks (CHUNK_NOT_LOADED).</li><li>Enough blocks in `output` and `input` (ITEM_MISSING with the first missing block).</li><li>A fitting tool for every block to remove.</li></ul>   Done on 2026-11-21: `Renderer.start` checks everything before the first block. A fitting tool is needed for blocks that need the correct tool for drops (stone, ores, obsidian); other blocks can be mined by hand. Blocks that can be replaced (grass, water) are replaced without tools. The upper halves of doors and plants and the heads of beds need no item. | ✅ |
| 7.3 | **RENDER_CANVAS:**<ul><li>Blocks from `output` first.</li><li>Mining with tools, with damage and the speed `renderMiningSpeed`.</li><li>`renderBlocksPerTick` within the tickBudget.</li><li>Liquids and falling blocks as placed by a player.</li><li>INVENTORY_FULL and broken tools during rendering, with the number of placed blocks.</li><li>Waiting for unloaded chunks.</li></ul><br>GameTests for administrators, allowBlockChanges and players with inventories.   Done on 2026-11-21: the helpers of MINE_BLOCK and PLACE_BLOCK, which are private in c0de, are copied (`Mining`, `Rights`). GameTests on all ten nodes on the VM: without input and rights (PERMISSION_DENIED), taking the blocks from the input (ITEM_MISSING with too few, nothing placed), mining dirt by hand and stone with a pickaxe into the output. Not covered by a GameTest: an owner who is an administrator, and allowBlockChanges switched on. | ✅ |
| 7.4 | CANVAS_FROM_WORLD: the region between two POSITIONs, air as not set or as air, no block data, CHUNK_NOT_LOADED.   Done on 2026-11-21: GameTest `theWorldIsCopiedIntoACanvas`. | ✅ |

## Sprint 8: Documentation and release 0.1.0

**Goal:** c0de paint is documented, tested on c0de.at and published.

| Task | Description | Done |
|---|---|:---:|
| 8.1 | **Handbook:**<ul><li>The handbook of `c0de_paint/cpaint` as a binder of c0de's handbooks, in English and German.</li><li>Pictures of the shapes, styles and Platonic solids.</li><li>README and CHANGELOG.</li></ul>   Done on 2026-11-21: `docs/reference/paint.md` and `docs/de/reference/paint.md`, generated into the book `c0de_paint:paint` by `scripts/generate_book.py`; the binder is crafted from an INCLUDE block and eight dyes in the colours of the rainbow, with a pink label (my decision); README and CHANGELOG. The pictures follow in 8.1.1. | ✅ |
| 8.1.1 | Pictures of the shapes, styles and Platonic solids for the handbook. |  |
| 8.2 | **Runner library for the program runner of c0de:**<ul><li>The library without Minecraft, `c0de-paint-runner-<version>.jar`.</li><li>RENDER_CANVAS writes the placed blocks layer by layer to a YAML file, which the tests compare with the expected result.</li></ul>   Done on 2026-11-21: module `runner` with `PaintRunnerLibraries` and `RunnerWorld`; RENDER_CANVAS appends a YAML document per call to `c0de-paint-render.yaml` (or the file in the system property `c0depaint.render`); INVENTORY_BLOCKS and CANVAS_FROM_WORLD raise INVALID_ARGUMENT. Its tests also validate the programs of the handbook in both languages. | ✅ |
| 8.3 | **Release 0.1.0 for all nodes:**<ul><li>GitHub, Modrinth (environment "client and server") and CurseForge.</li><li>Only with the consent of the user, who pushes the tag.</li></ul>   Prepared on 2026-11-21: the workflows `release.yml` and `curseforge.yml` from c0de net; the Modrinth project `zuHwh3ir` and the CurseForge project `1822987` (their IDs in `stonecutter.properties.toml`); the consent of the user was given on 2026-11-22.   Done on 2026-11-22: tag v0.1.0 on 46a07dd (pushed by the user); the release workflow built and tested all ten nodes and published to GitHub, Modrinth and CurseForge. | ✅ |
| 8.3.1 | The logo for Modrinth and CurseForge: the slashes of c0de with a paintbrush, 256 × 256 and 400 × 400 (`scripts/generate_logo.py`); also the icon of the mod. Modrinth project `zuHwh3ir` (slug c0de-paint).   Done on 2026-11-22. | ✅ |
| 8.3.2 | Test by the user before the release: the test server 1.21.1-fabric on the VM with c0de 0.7.0, c0de net and c0de paint; the development client of c0de paint (`./gradlew :1.21.1-fabric:runClient`) with c0de net in `run/fabric/mods`.   Set up on 2026-11-22. Done on 2026-11-22: the test of the user was successful; its only open finding belongs to c0de (task 21.1 there: long programs and disks). | ✅ |
| 8.3.3 | The description for Modrinth and CurseForge (`docs/modrinth.md`).   Done on 2026-11-22. | ✅ |
| 8.3.4 | Finding of the test: the first program of the handbook promised windows but drew only a box. Now a hut with two glass windows and an oak door; a GameTest runs the program of the handbook of the mod with an input inventory.   Done on 2026-11-22. | ✅ |
| 8.3.5 | The findings in c0de of the test are fixed in c0de 0.7.1 (its sprint 20). c0de paint is built and tested against 0.7.1 (`deps.c0de`); it still requires 0.7.0 or newer (`deps.c0de_min`). The test server on the VM and the development client run 0.7.1.   Done on 2026-11-22. | ✅ |
| 8.3.6 | **DRAW_SPIRAL** (requested by the user while testing): a spiral on the ellipse of DRAW_ELLIPSE that rises in a direction by `elevation` layers per voxel (FLOAT, default 1) up to the height `h`; the fill style draws the ramp to the axis. Unit tests `spiralsRiseByTheElevation` and `spirals`; the handbook in English and German.   Done on 2026-11-22. | ✅ |
| 8.4 | **c0de.at (in www-c0de, as its own sprint there):**<ul><li>The documentation of c0de 0.7.0 with the library types.</li><li>The new library `c0de_paint/cpaint` with its handbook in English and German.</li><li>Recipes for c0de paint, tested with the runner library.</li><li>Screenshots.</li></ul>    Done on 2026-11-24: www-c0de sprint 15, released as c0de.at 0.10.0. | ✅ |

## Sprint 9: Schematics and release 0.2.0

**Goal:** the issues found while writing the recipes of c0de.at are fixed, the BLOCK object is reworked after its review ([block_review.md](block_review.md)), and the new library `c0de_paint/schematics` reads schematics of Litematica and Create ([concept](concept.md#schematics-020)). Requested by the user on 2026-11-28; afterwards c0de.at shows the new version (www-c0de).

| Task | Description | Done |
|---|---|:---:|
| 9.1 | **Issues found for c0de.at (www-c0de sprint 15):** | ✅ |
| 9.1.1 | INVENTORY_BLOCKS with STYLE_RANDOM or a fuzzy gradient, used with the same chest as `input` of RENDER_CANVAS, can raise ITEM_MISSING (the blocks are counted before the random choice); the check counts what the style may take, or the handbook explains it.    Done on 2026-11-28: weights are chances, not stock, so the check can't know what a random style takes; the handbook says so at INVENTORY_BLOCKS and points to `blocks` "AVAILABLE" of RENDER_CANVAS (9.2). | ✅ |
| 9.1.2 | CANVAS_REPLACE drops the states of the blocks it replaces; the new rule of block_review.md, point 4.   Done on 2026-11-28: `Replacements` in `core` (match by id or id and states, the most specific key wins, the new block keeps the states it has, data kept unless the replacement has its own, "" leaves the voxel not set), used by CANVAS_REPLACE; unit tests `ReplacementsTest` and `replacedBlocksKeepTheirStatesAndData`; the handbook in English and German. | ✅ |
| 9.1.3 | Mirroring and rotating doors and stairs: the `hinge` of doors and the shape of stairs follow the transformation.    Done on 2026-11-28: the swaps existed, but blocks that left `hinge` or `shape` at their defaults had nothing to swap. CANVAS_ROTATE and CANVAS_MIRROR fill in the default states first (`PaintWorld.complete`); GameTest: a door without `hinge` gets the right hinge in the mirror. | ✅ |
| 9.1.4 | Ellipses and circles are mirror-symmetric for every radius (r = 3 and 5 aren't).    Done on 2026-11-28: the outline of a full ellipse is the edge of its filled disc (`Raster.Plane.outline`) instead of a path along the curve; arcs keep the path. Test `circlesAndEllipsesAreMirrorSymmetric` (radii 1 to 12). | ✅ |
| 9.1.5 | Bodies: the edges of small bodies stick out of their faces (dodecahedron r = 3); the sides of cylinders include both end discs; the fill of spirals is thin near the axis; the tetrahedron floats 0.42·r above its base.    Done on 2026-11-28: edge voxels of the Platonic solids outside their body move onto the nearest voxel of the surface (test `theEdgesOfSmallSolidsStayOnTheirSurface`). The other three are as designed and now documented: the faces of a cylinder are its whole surface, a ramp is one voxel wide near its axis, and with all corners at the distance r the tetrahedron's lowest corner lies r/√3 below the center. | ✅ |
| 9.1.6 | Documentation: what RENDER_CANVAS does with soft blocks without tools and with drops without output; CANVAS_COUNT counts air, CANVAS_MATERIALS doesn't; the name of the configuration file for `allowBlockChanges`; the limit of CANVAS_FROM_WORLD (128 per axis); the first example of the handbook uses DRAW_BLOCK for single voxels; the German sentence on CANVAS_CLEAR.    Done on 2026-11-28 with the handbook (9.8), in English and German. | ✅ |
| 9.1.7 | The errors of the library show their `name` in the report of the program runner; the constant C0DE_PAINT_VERSION like C0DE_NET_VERSION.    Done on 2026-11-28: the constant C0DE_PAINT_VERSION. The missing `name` of library errors in the report of the program runner comes from c0de's runner, which only knows the names of c0de's errors: noted for c0de. | ✅ |
| 9.2 | **BLOCK after the review:** the element `data` (block entity data as SNBT) in BLOCK and in the voxels of canvases; carried by styles, CANVAS_GET/SET, the transformations and CANVAS_FROM_WORLD; RENDER_CANVAS places it (decided by the user on 2026-11-28: always; inventories keep their contents and are refilled from the inventories). RENDER_CANVAS gets the parameters `contents` ("REQUIRED", "AVAILABLE", "NONE") and `blocks` ("REQUIRED", "AVAILABLE") and the result `missing` ([concept](concept.md#block-data-and-missing-blocks-020)). Programs of 0.1.0 keep working.    Done on 2026-11-28: `Block` and BLOCK with `data`; the canvas format 2 (format 1 still loads); transformations and CANVAS_REPLACE keep it; CANVAS_FROM_WORLD reads it; RENDER_CANVAS places it, fills inventories from `output` and `input` (`contents`), skips missing blocks (`blocks`) and returns `missing`; with input, loot tables, bees, the items of suspicious blocks and lecterns are left out; the data of command blocks needs an administrator. GameTest `inventoriesAreFilledFromTheInput`. | ✅ |
| 9.3 | **Items of blocks:** one mapping in the mod layer for RENDER_CANVAS and the lists (slabs, candles, sea pickles, turtle eggs, snow layers, flower pots, buckets, parts of multi-block structures, blocks without an item); RENDER_CANVAS takes buckets and gives back the empty ones; CANVAS_ITEMS.    Done on 2026-11-28: `BlockItems` (slabs, candles, sea pickles, turtle eggs, snow, flower pots, buckets for water, lava and waterlogged blocks, parts of multi-block structures); RENDER_CANVAS gives empty buckets back; CANVAS_ITEMS in c0de_paint/cpaint. | ✅ |
| 9.4 | **Reading schematics in `core`:** an NBT reader (gzip, all tag types, limits against huge or deeply nested data); readers of `.litematic` (versions 5 to 7, several regions, negative sizes, packed block states) and `.nbt` (palette and palettes, block data); the `replace` rule; unit tests with small files written by Litematica and Create.   Done on 2026-11-28 in `core/schematic`: `Nbt` (reading with limits of size and depth, writing, SNBT) and `Schematic` (`.litematic` 5 to 7 with several regions, negative sizes and states packed across longs; `.nbt` with `palette` or `palettes`; block entity data without position and id; air and structure voids not set; an `Upgrader` for older data versions); `SchematicTest` builds the files like Litematica and Create do. Real files of both mods follow in the test of 9.9. | ✅ |
| 9.5 | **Files from the client:** the payloads of c0de paint on both loaders and all nodes (the first networking of the mod, after c0de net); the client reads only inside `schematics`, refuses bad names, sends the file in parts; `maxSchematicSize`, `allowSchematics`; timeouts; the errors CLIENT_UNAVAILABLE and SCHEMATICS_DISABLED.    Done on 2026-11-28: `SchematicRequestPayload`, `SchematicAnswerPayload` (parts of 30,000 bytes) and `SchematicCancelPayload`; `PendingFiles` on the server (60 s, cancelled when the process ends); `ClientSchematics` with `SchematicFolder` (in `core`, also for the runner): only inside `schematics`, also after links; `allowSchematics`; the Fabric client entry point. GameTests with `LocalSchematics`, a stand-in for the clients of test players. | ✅ |
| 9.6 | **The library `c0de_paint/schematics`:** SCHEMATIC_LOAD, SCHEMATIC_MATERIALS, SCHEMATIC_MISSING and SCHEMATIC_LIST; the data fixer for older files; GameTests with schematics in the folder of the test client or a test hook.    Done on 2026-11-28: SCHEMATIC_LOAD, SCHEMATIC_MATERIALS, SCHEMATIC_MISSING and SCHEMATIC_LIST in `core` (`SchematicsLibrary` with the interfaces `Files` and `Server`); `MinecraftSchematics` with the data fixer (block states, also in the form {id, properties} of 26.3, and block entities) and the registry. GameTests `schematicsAreReadUpgradedAndCounted` (a structure of 1.16.5 with grass and an old sign) and `schematicsNeedThePlayerOnline`. | ✅ |
| 9.7 | **Runner library:** the schematics from a folder on disk (`c0depaint.schematics`).    Done on 2026-11-28: `RunnerSchematics` reads the folder of the system property `c0depaint.schematics` (default `schematics`); no data fixer, only blocks of `minecraft` count as available. | ✅ |
| 9.8 | **Handbook** in English and German: the BLOCK element `data`, CANVAS_ITEMS, the new chapter on schematics with examples; CHANGELOG.    Done on 2026-11-28: the handbook in English and German, the book of the mod generated from it; CHANGELOG and README. | ✅ |
| 9.9 | Tests on all nodes; the test of the user in the game with real schematics of Litematica and Create; release 0.2.0 with the consent of the user, who pushes the tag. Then c0de.at (www-c0de). Waits for 9.10 to 9.12, which the user added after the test.    Done on 2026-11-28: all nodes green on the VM; released as 0.2.0, the tag v0.2.0 is pushed by the user. | ✅ |
| 9.9.1 | The test of the user in the game: the Roswaal schematic (.litematic and .nbt) and others placed with `run/fabric/c0de/schematic.yaml`; far areas are loaded for RENDER_CANVAS.   Done on 2026-11-28: "my tests were fine". | ✅ |
| 9.10 | **Blueprints of Axiom:** SCHEMATIC_LOAD, SCHEMATIC_MATERIALS, SCHEMATIC_MISSING and SCHEMATIC_LIST read `.bp` files (the user asked for ".ab"; the files of Axiom are `.bp`). The format comes from the open sources of the AxiomPaperPlugin: the magic number, the header, the thumbnail and the blocks in sections of 16³ like chunks, versions 0 to 2.    Done on 2026-11-28: `Schematic.blueprint` (header and thumbnail skipped, sections with entries that don't span longs, the block entities by section, the bounds of the blocks), test `blueprintsOfAxiomAreRead` with a file as Axiom 4 wrote it. | ✅ |
| 9.11 | **EXPORT_SCHEMATIC** in c0de_paint/schematics: a canvas as `.litematic`, `.nbt` or `.bp`, chosen by the extension, into the folder `schematics` of the client of the player (a new payload with the file in parts); an SNBT reader for the block data; the data version of the server and the types of the block entities; `overwrite` and SCHEMATIC_EXISTS (1108); the client setting `allowSchematicWrites`; the runner writes into its folder.    Done on 2026-11-28: `SchematicWriter` (all three formats, a gray PNG for Axiom), `Nbt.parse` (SNBT), `SchematicWritePayload`, `SchematicFolder.write` (temporary file, then moved), `MinecraftSchematics.blockEntityType`; tests of the round trip through every format, GameTest `canvasesAreExportedAndSaved`. | ✅ |
| 9.12 | **LOAD_CANVAS and SAVE_CANVAS** in c0de_paint/cpaint: a canvas as a YAML file with the extension `.canvas` in the folder `schematics`, readable and editable (a palette, rows of voxels along x); the same way to the client as 9.11; SCHEMATIC_LIST also lists `.canvas` files. Handbook in English and German for 9.10 to 9.12.    Done on 2026-11-28: `CanvasFile` with SnakeYAML Engine (compileOnly, embedded by c0de); the constants of the file errors also in c0de_paint/cpaint; the book generator keeps the language of YAML blocks. | ✅ |
| 9.13 | **Plain file names** (asked by the user on 2026-11-28): names with `:`, `/` or `\` are refused when reading or writing canvases and schematics, so there is no way out of the folder `schematics`. No subfolders: SCHEMATIC_LIST loses its parameter `folder` and lists only the folder itself; also refused: the other characters Windows doesn't allow, names that start or end with a dot or a space, the device names of Windows; files that are links are neither read, written nor listed, and every file must have the real folder as its parent. Tests in `core`, the runner (with a link to a file outside, on Linux) and the GameTests; handbook, concept.    Done on 2026-11-28: `SchematicNames` checks plain names, `SchematicFolder` reads, writes and lists only regular files directly in the real folder; test `linksDontLeadOutOfTheFolder` ran on the VM (Linux). | ✅ |

## Sprint 10: Memory and c0de 0.7.3

**Goal:** c0de paint takes as little memory as it can in a modpack, and it is built against c0de 0.7.3. Requested by the user on 2026-12-24 after the same work on c0de (c0de sprint 22: "proceed with optimizing c0de-net and c0de-paint as well"). Nothing changes for players, so there is no release.

| Task | Description | Done |
|---|---|:---:|
| 10.1 | **Measurement:** the memory of a dedicated NeoForge 1.21.1 server (Java 21, 2 GB of heap, idle for 90 s after the start, heap after two forced garbage collections, two runs each; the method of c0de task 22.3).  Done on 2026-12-24: with c0de 0.7.3 162.2 and 162.4 MB, with c0de 0.7.3 and c0de paint 0.2.0 162.6 and 162.9 MB: c0de paint takes about 0.5 MB, which are its loaded classes and its handbook. The mod jar (0.4 MB) embeds no libraries; the YAML of the canvas files is read with the snakeyaml of c0de. Canvases store sections with a palette, only for content, and copies are copy on write (task 3.2); they exist only while programs use them. Nothing to change. | ✅ |
| 10.2 | c0de paint is built and tested against c0de 0.7.3 (`deps.c0de`); `deps.c0de_min` stays 0.7.0. The development runs of Fabric before 26.1 need only snakeyaml any more: c0de 0.7.3 has no embedded kdbx and Bouncy Castle. The runner of c0de 0.7.3 names the errors of libraries in its report (c0de task 22.1, the open point of 9.1.7): the test `theReportNamesTheErrorsOfTheLibrary` of the runner library expects `name: CANVAS_LIMIT`.  Done on 2026-12-24. | ✅ |
| 10.2.1 | Library updates: Gradle 9.9.4 and Stonecutter 0.10.1 as in c0de and c0de net (Dependabot pull request 2 offers Gradle 9.9.3 and closes when main has the update), the latest Fabric API and NeoForge of every node for building and testing. SnakeYAML Engine and JUnit are the newest. | ✅ |
| 10.3 | Tests on all nodes: unit tests, runner, GameTests locally and on the VM; CI after the push, which waits for the consent of the user.  Locally on 2026-12-25: `./gradlew build` (the unit tests of `core` and the runner, formatting) and the GameTests of all ten nodes with new test worlds pass (76 tests on 1.21.1-fabric, 14 on 1.21.1-neoforge, 77 on each of the others). On the VM on 2026-12-25 (commit 61ed09d): `./gradlew build` and the GameTests of all ten nodes pass with the same numbers. After task 10.2.1 (commit 4ad1567) on 2026-12-25: locally `./gradlew build` and the GameTests of all ten nodes pass with the same numbers; CI on GitHub passes (formatting, unit tests on Linux and Windows, GameTests of all ten nodes). On the VM on 2026-12-26 (commit 4ad1567): `./gradlew build` and the GameTests of all ten nodes pass with the same numbers; the VM downloads at about 36 MB/s since the host's Wi-Fi adapter has no Receive Segment Coalescing. | ✅ |

## Sprint 11: c0de 0.7.4

**Goal:** built and tested against c0de 0.7.4 and released as 0.2.1 (requested by the user on 2026-12-26).

| Task | Description | Done |
|---|---|:---:|
| 11.1 | `deps.c0de` 0.7.4 (`deps.c0de_min` stays 0.7.0), Loom back-compat 0.4.3 → 0.4.4. No open Dependabot pull requests; the other libraries and loaders are the newest.  | ✅ |
| 11.2 | Tests on all nodes: unit tests, runner, GameTests locally and on the VM, CI.   Done on 2026-12-26 for commit e9628a6: locally and on the VM `./gradlew build` and the GameTests of all ten nodes pass with new test worlds (76 tests on 1.21.1-fabric, 14 on 1.21.1-neoforge, 77 on each of the others); CI on GitHub passes. | ✅ |
| 11.3 | Release 0.2.1 (patch release, requested by the user on 2026-12-26): version, changelog.   Released on 2026-12-26 from commit eb8a449 (tag v0.2.1): the release workflow built and tested every node and published the GitHub pre-release (21 files), Modrinth (client and server) and CurseForge. | ✅ |

## Risks

| Risk | Mitigation |
|---|---|
| Large canvases take a lot of memory and make the saved cursors big. | Sections with a palette, only for content; compact saving; the limits of the configuration. |
| Rotating by any angle makes shapes look ragged. | Nearest-voxel sampling; the handbook recommends drawing 2D shapes in tilted planes instead of rotating them. |
| Block states can't be rotated about x and z with the means of Minecraft, which only rotates about y. | Own mapping of `facing`, `axis` and `half`; states that don't fit stay unchanged (best effort, decided in the review). |
| Rendering big canvases lags the server. | `renderBlocksPerTick` with a maximum of 1024, inside the tickBudget. |
| c0de 0.7.0 changes the interface of libraries. | Only additions; c0de net keeps working without changes. |
