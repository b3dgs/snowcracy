# Snowcracy game design

## REQ-01 Initial scene

The game opens on the piste map of a random ski area, seen from the front as on a printed plan: sky, far ranges, snow,
rock, forest, town, runs, lifts, names, services, title and legend. The area is always the one of the seed 38 with the
default settings, so that the first map is the same everywhere.

- The map takes a few seconds to draw: a loading worker does it, behind the text `map.drawing` on a plain blue ground.
  A web page has a single thread: the drawing stops for a moment every 16 ms (`Pause`), so that the page goes on.
- Space, Enter, a click, a tap or the button A of a gamepad asks for the area of the next seed. The map shown stays
  until the new one is ready, and a press meanwhile does nothing.
- A map that cannot be drawn leaves the text `map.failed`, the error in the log, and the next press still works.
- The map keeps an aspect between 3:2 and 16:9 in the middle of the frame, the rest in plain blue. It is painted with
  one pixel per pixel of the frame, from 960 to 2560 wide, and scaled beyond.
- Another size of the display (a window, a fold, a split screen), once steady for 0.3 s, paints the same area again.

There is no HUD, audio or simulation yet, and nothing can be built on the map. The operating system controls exit.
Desktop covers the primary display at its current mode. Android fills the
activity window, in landscape, hides system bars and resumes after backgrounding. iOS fills its
window, in landscape, and resumes the same way. A web page is filled by the frame.
The game never requests a video mode switch. The desktop window title is the
localized game title. The state lives in
[MapScene](../game/src/main/java/com/b3dgs/snowcracy/scene/MapScene.java), which also counts
the update steps and the simulated seconds.

## Piste map

[PisteMap](../game/src/main/java/com/b3dgs/snowcracy/map/PisteMap.java) goes from the settings of an area to its
picture, without the engine renderer: any thread can do it, and the same settings give the same area on every system.

1. `terrain`: a height field of 10 by 10 km from the `MapSettings` (seed, highest summit, steepest slope, flat ground,
   forest, difficulty of the lift access, exposure), cut by rivers, with a lake and the far ranges behind.
2. `panorama`: the place of each point of the ground on the picture, and what hides what.
3. `resort`: the lifts, then the runs, found on the real slopes: they go down, follow the shape of the mountain, may
   leave or meet other runs, and have the grade of their steepest 150 meters. Every station and every run is reached
   from the town and leads back to it. Then the town, its roads, the services and the names. A resort is planned with
   a view of 1920 by 1200, so that it is the same at every size of picture.
4. `painting`: the picture, without runs or text.
5. `overlay`: runs, lifts, symbols, names and legend over the picture. A name follows its run or its lift letter by
   letter. It looks for a free place, tries a smaller size, and is left out when there is none.

Only the seed changes in the game; the other settings have no screen. Known limits: 4 of 64 areas with all their
settings at an extreme have fewer than 5 lifts, 3 of them none, and a name may be left out on a crowded map.

## Launch

[Game.java](../game/src/main/java/com/b3dgs/snowcracy/Game.java) gives the launchers
of the engine all they need, the same on every platform:

- `Game.createOptions()`, the `LaunchOptions`: the title of the strings in the
  language of the system, the display request (`FULL_WINDOW`), the update rate,
  and the resources of the game (`context.getOptions().shaders()` in a scene,
  where the renderer reads the shaders of the custom filters too).
- `Game.create(context)`, the `GameFactory`: the first scene, from the
  `GameContext`, which holds the platform, the renderer, the frame to draw
  (`getWiring().getCommands()`), the devices, the sound output and the saves.

The launcher opens and closes all of these, and the first scene gives the frame
the size of the surface when it is entered. The launch gives no name to the
saves, which then stay in memory: a game that saves adds
`withStorage("<name>")` to the options.
Desktop starts with the `DesktopLauncher` of the engine, which draws with OpenGL
where it is available and with AWT otherwise; the argument `--awt` of the JAR
takes AWT. Android extends the `GameActivity` of the engine, and iOS its `GameApplication`. A web page starts with the
`WebLauncher` of the engine: it has no class path, so its launcher gives `Game.createOptions(resources)` the files
beside the page, and asks for no full screen, which stays with the browser. The engine sets the language of the browser
once the options are made: the title of the page is the English one, and the texts a scene loads are in the language of
the player. `GameTest` launches the game without a window, with `GameLaunch`
on the headless platform of `lionengine-test-support`.

## Packages

Each module has its own package tree under `com.b3dgs.snowcracy`, one package per
responsibility, each with its `package-info.java`; a test is in the package of
the class it tests. The shared logic of the `game` module:

| Package | Role | May call |
|---|---|---|
| `com.b3dgs.snowcracy` | `Game`, what the launchers and the editor call: update rate, resources, launch options, first scene. It holds no rule of the game | All the packages below |
| `com.b3dgs.snowcracy.scene` | The scenes: their state and the frame they draw. `MapScene` | `map`, `overlay`, `strings`, `terrain`, the engine |
| `com.b3dgs.snowcracy.map` | An area, from its settings to its picture: `PisteMap` | The packages below but `strings` |
| `com.b3dgs.snowcracy.overlay` | Runs, lifts, names, symbols and legend over the picture: `MapOverlay`, and the outline fonts | `resort`, `panorama`, `terrain`, `numeric` |
| `com.b3dgs.snowcracy.painting` | The picture of the mountain, the forest and the town: `MapPainter` | `resort`, `panorama`, `terrain`, `numeric` |
| `com.b3dgs.snowcracy.resort` | The lifts, runs, town, services and names of an area: `ResortPlanner`, `Resort` | `panorama`, `terrain`, `numeric` |
| `com.b3dgs.snowcracy.panorama` | The view of the area from the front: `Panorama` | `terrain`, `numeric` |
| `com.b3dgs.snowcracy.terrain` | The ground of an area: `MapSettings`, `Terrain` | `numeric` |
| `com.b3dgs.snowcracy.numeric` | Grids, noise and functions with the same result on every system, and `Pause`, which cuts a long computation into slices | The engine |
| `com.b3dgs.snowcracy.strings` | The texts the player sees: `Strings` | The engine |

Add a package for each new subject (for example `world`, `view`, `input`,
`audio`, `save`) with its row here; no package calls the root one. The resources
are in the folder of the root package (`Game.RESOURCES`), the strings files in
its folder `strings/`.
The other modules have one or two classes and one package each, `desktop`,
`editor`, `android`, `ios` and `web`: split one by the same rule when it grows, for example
the playtest hooks of `editor` from its actions and trait factories.

## Update rate

`Game.RATE` in [Game.java](../game/src/main/java/com/b3dgs/snowcracy/Game.java) is
the one place that sets the fixed steps per second (60). The loop takes it
from the launch options, the engine defaults otherwise (no frame rate cap:
the display paces the frames). `GameTest` runs the logic on a simulated clock
at `Game.RATE` and at 50. The playtest hook gives the editor the same rate
(`getUpdateRate`), so a playtest script counts the steps of the game.

## Requirements of the game

[design.md](design.md) says what the game must be: what is decided, what is only proposed and what is still open.
Read it before adding a rule, a view or a setting. This page describes what the build does.

## First scene check

[first-scene-check.json](../game/src/test/resources/first-scene-check.json) is
the one acceptance check of the first frame, version 2, named `piste-map`: the blue sky at the top and the snow in
the middle, which neither the text shown before the map nor a screen of one color has.

- `aspect` (optional): the `width` and `height` ratio of the logical frame. The
  readers look for the largest centered rectangle of that aspect in the capture.
  The map gives none: its regions are inside the map on every display wider than high.
- `regions`: one or several, each with a `name`; its place `x`, `y`, `width` and
  `height` in fractions of the frame, from the top left; and the share of its
  pixels within `tolerance` of `color` on each channel, which must be between
  `coverage` and `most` (under 1.0 to refuse a plain color).

The desktop screen test (`-DscreenTest=true`) and
[check-android.py](../scripts/check-android.py) read it, and
[check-web.py](../scripts/check-web.py) and [check-ios.py](../scripts/check-ios.py) read it with the code of the
second. On iOS, the camera housing and the home indicator may hide
1.5 % of the screen, which the check leaves aside in each region. To replace it,
give the new scene a name, a description, its aspect when it has one, and the
regions that tell it from a wrong frame. A check these fields cannot express
changes the two readers, and their tests: `DesktopTest` and
[test_check_android.py](../scripts/test_check_android.py).

## Strings

One strings file per language (`en`, `fr`, `es`, `de`, `pt`, `it`) in
`game/src/main/resources/<package path>/strings/`, format `lionengine.strings`,
loaded by `Strings.load` with the engine `StringTableLoader` from the class
path, or from the files of the web page. English is the reference and the fallback. `StringsTest`
checks identical keys and placeholders with `StringTable.findProblems`, both ways,
and that every character is in `Strings.FONT_CHARACTERS`. The engine ships no font and no character set (the
agent pack says so), so the character set is the game's own choice: the one the
bitmap font must have, in cell order, printable ASCII then the letters of these
languages.

The texts are drawn from the outlines of the font Inter, bold, bold italic and regular, in the files
`fonts/*.glyphs` of the game resources: outlines turn and scale with the lines of the map. `scripts/export-font.py`
writes them from the font files, with the characters of `Strings.FONT_CHARACTERS` only: run it again after a change of
these characters. `FontsTest` checks that each font has them all. The names of the summits, runs, lifts and
towns are texts too: a file may give any names in its language, not translations. The names in French, Spanish, German,
Portuguese and Italian are not checked by native speakers.

## Assets

Every file under `game/src/main/resources` (and `desktop/src/main/resources` or
`android/src/main/assets` once they exist) has an entry in the `provenance.json`
of its folder: author, source, SPDX license and tools. Unlike the engine's
folder-wide `lionengine.provenance`, entries are per file (format
`game.provenance`), so a missing or unused entry is visible.
[check-assets.py](../scripts/check-assets.py) checks the entries, lowercase
hyphenated names and size limits per type, then validates the data files with
the editor; build it first with `mvn -q -DskipTests package`. The icons of the
desktop application live in `desktop/src/main/package` under the same rules.
Provenance files and playtest scripts are development data: they are left out
of the desktop jar (shade filters of desktop/pom.xml), of the APK (packaging
block of android/build.gradle.kts), of the iOS application (resources of ios/build.gradle.kts) and of the web page
(`webAssets` of web/build.gradle.kts), and [check-apk.py](../scripts/check-apk.py) and
[check-web.py](../scripts/check-web.py) refuse a package or a page that holds one.

## Logo and icons

The logo is a map pin with a gold crown over the four piste colors, in front of a folded piste map. Its sources are in
[docs/logo](logo): `logo.svg` (the whole logo), `badge-name.svg` (the pin with the title), `badge.svg` (the pin
alone), `icon.svg` (the pin over the map, from 128 pixels) and `icon-small.svg` (the pin alone, below). A change of
the logo changes every file made from them:

| File | Use |
|---|---|
| `desktop/src/main/package/icon.png`, `icon.ico`, `icon.icns` | The desktop application on Linux, Windows and macOS |
| `images/icon.png` of the game resources, 64 pixels | The desktop window (`Desktop.createOptions`) and the web page |
| `android/src/main/res`: `mipmap-anydpi/icon.xml` and what it names | The adaptive icon of Android: the map behind, the pin in front, and one color for the themed icons |

The iOS application has no icon.

## Editor

The `editor` module is the engine editor with the extensions of this game,
never shipped: `java -jar editor/target/snowcracy-editor.jar` opens its window, or
runs a command (`validate`, `serve`, `playtest`, `render`; `help` lists them). The root `.mcp.json` declares the agent server
`editor` on the game data; it needs `mvn -q -DskipTests package` first.
The playtest hook runs the initial scene, named `first-scene` in a script, and
reads the probes `steps` and `time`. It runs no loading worker: its pictures show the text before the map. Scripts live in `playtests/` beside the
game data, each with its provenance; `EditorTest` validates every data file
and runs the script `first-scene.json`; a new script gets its own test.

## Starting a new game

Replace REQ-01 with the desired scene and its observable acceptance checks.
Record controls, update rules, save format and asset ownership here as needed.
Keep undecided items marked TO BE DEFINED. Document consequential choices
with alternatives and test evidence in docs/decisions/, a folder the first one creates.

## TO BE DEFINED

- Where the player chooses the language.
- The screen of the settings of a random area.
- The level format, and the playtest hook on a level instead of the initial
  scene.
