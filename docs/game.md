# Snowcracy game design

## REQ-01 Initial scene

The game opens on the saved resort when there is one ([Saved game](#saved-game)), and otherwise on the piste map of a
random ski area, seen from the front as on a printed plan: sky, far ranges, snow,
rock, forest, town, names, services, title and legend. The area is always the one of the seed 38 with the default
settings, so that the first map is the same everywhere. It has no lift and no run: the player places them
([Lifts and runs of the player](#lifts-and-runs-of-the-player)), and a [guide](#first-minutes) shows a new player how.

- The map takes a few seconds to draw: a loading worker does it, behind the text `map.drawing` on a plain blue ground.
  A web page has a single thread: the drawing stops for a moment every 16 ms (`Pause`), so that the page goes on,
  also while a picture is decoded (`PausedStream`). The same worker reads the pictures of the weather, of the
  buttons, of the skiers, of the cars and of the evening before the first map (`FirstPictures`), so that the first frame
  does not wait for them. The shaders are prepared then too: the frame that shows the map has less to do.
- The button `tool.new` (key N, button Y of a gamepad) opens the screen of a [new game](#new-game). The map shown stays
  until the new one is ready, and a press meanwhile does nothing.
- The button `tool.exit` (key Q) ends the game: it closes the window on a computer and the activity on Android. A web
  page goes back to the one before it, or starts again in a tab opened for the game. The game is saved first, so one press is
  enough. Where it cannot be saved, the button asks to be pressed again within 4 seconds. An iOS application never ends by itself, so it has no such button.
- A map that cannot be drawn leaves the text `map.failed` and the error in the log. The next press goes back to the map
  shown before, or to the next area when there is none.
- The map keeps an aspect between 3:2 and 16:9 in the middle of the frame, the rest in plain blue. It is painted with
  one pixel per pixel of the frame, from 960 to 2560 wide, and scaled beyond. The player looks at it closer with
  the [zoom](#zoom).
- Another size of the display (a window, a fold, a split screen), once steady for 0.3 s, paints the same area again,
  with what the player planned.

The [sound and the music](#sound-and-music) start with the first picture, and the game is the same without them.
Desktop covers the primary display at its current mode. Android fills the
activity window, in landscape, hides system bars and resumes after backgrounding. iOS fills its
window, in landscape, and resumes the same way. A web page is filled by the frame.
The game never requests a video mode switch. The desktop window title is the
localized game title. The state lives in
[MapScene](../game/src/main/java/com/b3dgs/snowcracy/scene/MapScene.java), which also counts
the update steps and the simulated seconds.

## Zoom

The map is looked at from seven closenesses, each about 1.4 times the one before, up to 8 times the whole map. It is not
an enlarged picture: each closeness is painted again with its own details, one pixel per pixel of the display.

| Action | Mouse or finger | Key | Gamepad |
|---|---|---|---|
| Look closer, from farther | Wheel, two fingers, buttons + and − | +, − | RB, LB |
| Move the map | Drag it | Arrows | D-pad |

- The place under the pointer, or between the fingers, stays there. The keys zoom around the pointer too, and around the
  middle when there is none on the map. The map never leaves the display.
- A press that moves the map by more than 6 pixels is no click: what a click does is done when the button is released.
  The tools work the same at every closeness, and the pointer catches what is as near on the display.
- From closer the snow shows its relief and the tracks of the groomers, the rock its cracks, the trees their branches and
  the houses their windows. Runs bend smoothly, their names and arrows come back along them, and the marks grow by 2.3
  only when the ground grows by 8. The title and the legend are shown on the whole map only.
- `MapViewer` keeps the picture of the whole map, and over it tiles of 512 pixels: those of the ground, and the
  transparent ones of the runs, lifts and names. Workers paint those of the closeness where the map goes as soon as it
  starts to glide, the nearest to what the player looks at first: the pointer, or the middle without it. The whole map
  and the tiles of other closenesses are drawn smoothed meanwhile (`shaders/smooth.frag`), so the map never stops. The
  renderer without a graphics card draws them without smoothing.
- All the workers paint what the display misses, once the same closeness is asked for 0.1 second: a turn of the wheel
  through several ones paints the last one only. What nobody waits for yet is painted by a third of them: the tiles
  around the display, and, once the map and the pointer are still for 0.2 second, what the next zooms would show around
  the same place: one closeness more, one less, then two more. A zoom to what is painted ahead is sharp as soon as the map
  rests. All the panels of the map share the same workers.
- The launchers give the map workers of its own (`Game.create(context, painters)`), 2 to 6: about half of the processors
  on a computer, a quarter on a phone. A web page has a single one, which shares its time with the game: it
  starts when the map rests, and paints nothing ahead but the tiles around the display.
- The tiles painted ahead and those that left the display are kept, 8 to 144 with the memory of the device, 24 in a web
  page. A change of the snow or of the town reaches all the tiles of the display in the same frame, and those painted ahead once the
  look is the same for half a second, without painting them again. A change of the plan draws the runs, lifts and names
  again, not the ground.

## Neighboring resorts

An area has a neighbor at its left, one at its right, and one in the opposite valley, the same each time (`Neighbor`).
The one in the opposite valley is a resort, and so is one of the others at least: the last one can be a free mountain.
While the whole map is shown, a yellow signpost at its edge names each one and tells what is between, a pass, a far
valley, or the ridge at the top of the map, or that the mountain is free.

- A press on the sign, or Page up and Page down for the left and the right, unfolds the map: the mountain of the neighbor
  is created and painted by a worker while the days go on, then the map slides there. The next time it only slides. The
  map can also be dragged from one resort to the other, at every closeness.
- The title is the one of the resort in the middle of the display. The lifts and runs of a resort for sale are
  pale, nothing can be selected or placed there, and a tool brings the map back to the first resort of the player. The
  panels keep the days and the figures of the player.
- **Buying.** The panel at the top left tells what is for sale, its price, the money that is not set aside for works, and
  what is missing (`Sale`). Its button is pressed twice within 4 seconds, as nothing gives the money back, and it is grey
  without enough money. The price is that of the [budget](#budget).
- **Merging.** A second button merges instead: nothing is paid, and the former owners keep a share of what the resort
  earns, every day (`MergerRules`, `merger` of `budget.json`). They accept when the reputation of the first resort is
  high enough; until then the button is grey and the panel tells the reputation it takes. It is pressed twice too.
- **Opening a free mountain.** Nobody built lifts there: it has a village, its ground and nothing else, and its sign tells
  it. The right to build there is paid at once (`concession` of `budget.json`), with a button pressed twice, and there is
  nothing to merge with. The player then builds its lifts, its runs and its town from nothing, and can link it as any
  other resort once it has lifts. Its village costs its upkeep and its offices from the first day.
- **Several resorts.** `Estate` keeps the resorts of the map. One that was bought, or that merged, takes the colors of the first, and is
  run the same way while it is the one shown: its lifts, runs, snow cannons, town, visitors, orders and price of the
  lifts. All live at the same time, with the same days, weather and money (`Country`, `Treasury`). The tool in hand goes
  with the player from one to the other, but a line half drawn is finished or given up first. While a resort for sale is
  shown, the panels are those of the first one.
- **Links.** A neighbor of the player can be linked to the first resort, from the panel shown over it: the panel tells
  what the link is, its length, its duration and its price, and a button asks for it (`ResortLink`). It is one of
  the [works](#works), and can be given up until it is finished. There is one link for a neighbor.
  - `LinkFinder` looks for the shortest cable between two stations from which ski runs start, one of each resort. It
    passes over the ridge or over the edge of the map (`Border`), at most 60 m under the ground between its masts. It is
    a gondola up to 3 km, and a cable car if it is longer or steeper. The offer follows the lifts the player places: a
    lift nearer to the other resort makes the cable shorter, or possible when nothing could reach it.
  - Lifts that arrive less than 150 m from each other need no cable: a path links them, for the price of 500 m of run. A
    yellow mark shows it.
  - The link runs in winter, when the wind at its highest point allows it, and when skiers can go to it from the town and
    come back, on both sides. The panel says why when it is closed. Its crew costs 900 Flakes on a day it runs, beside its power and its upkeep.
  - One pass then opens both resorts: its usual price counts the kilometers of open runs of all the linked resorts. Up
    to 60 % of the skiers of each resort spend a part of the day in the others, in proportion to the runs there and
    within what the link carries: 3 times its skiers an hour on a day. They queue there, and judge the day by both. Neighbors linked to the first resort are
    linked to each other through it.
  - `LinkLayer` draws the cable, its stations and its cabins over the map, on both sides of the range.
- The signs leave their place to the cards and to the buttons of what is drawn.
- Each resort has its own panel: a `PisteMap` with its ground, its lifts and its pictures, as large as the first one. Its
  ground goes on from the one of the player (`Fold`): near the edge it takes the same altitudes, and it has the same
  lowest ground, tree line, sun and far ranges. The valley, its river and its road go on, and what is random in the
  painting is read at the place on the map, so that the fold is not seen. The first panel never changes.
- The snow, the sky, the light, the clouds and the fog go over all the panels. The weather and the snow are those of the
  player.
- The sign at the top, or the key X, turns the map to the opposite valley: a sheet of paper passes over the display and
  the other side of the map is behind it. It is the same range seen from behind (`Ridge`): the same summits with their
  names and altitudes, left and right swapped, over slopes of their own. This side looks the other way: the compass, the
  sun and the moon follow. The same sign, the same key or a tool brings the map back, and the signs of the sides are not
  shown there.
- A resort of the player is in the saved game (`Partner`) with its link, and the sign unfolds it as it was left. Nothing of one for
  sale is saved: the sign unfolds the same one again. A display of another size shows again
  the panel in its middle, on the same side.
- **Figures.** The second neighbor is a resort in 60 % of the areas, else a free mountain. A resort for sale has 45 to 85 % of its lifts
  built. It costs 30 % of what it cost to build x its worth, a merger takes a reputation of 70 % and then 15 % of the income x its worth, in whole percents, and the right to build
  on a free mountain costs 3 million. The link is a gondola up to 3 km and 100 % of slope, else a cable car up to 5.7 km and 150 %.
- **Worth of a resort for sale.** Its price follows what it can earn (`WorthRules`, `worth` of `budget.json`). The worth is that of the side its main face looks at, x 0.7
  behind the ridge, where the runs are steeper and draw fewer people:

  | Main face | Beside the first resort | Behind the ridge |
  |---|---|---|
  | North or east | 100 % | 70 % |
  | West | 80 % | 56 % |
  | South | 60 % | 42 % |

## First minutes

A new player is guided on the map itself (P-77), as with a pencil on a paper map: dashes in purple show the way of a first lift, then of a first
run, a circle drawn by hand goes around what to press, and one small paper note at a time says what to do.
[Guide](../game/src/main/java/com/b3dgs/snowcracy/guide/Guide.java) finds the next advice from what is on the
map, so the player can do things in another order, elsewhere, or undo them:

| Advice | Until |
|---|---|
| Press the tool of the lifts, click the town, click the other end, click again to plan it | A lift is planned |
| Press the tool of the runs, click the top of the lift, draw down to the town | A run is planned |
| Let the time run: what is planned is built day after day during the works season | The winter starts, or the time runs |
| Let the time run again in winter | The time runs |
| A run opens with 20 cm of snow, told by the snow report, shown while nothing is open | A run opens |
| Look at the visitors | Their card is asked, or a skier followed |
| Look at the town | The town is shown |
| The guide is over, and its box brings it back | 20 seconds |

- [LiftIdea](../game/src/main/java/com/b3dgs/snowcracy/guide/LiftIdea.java) looks for a first lift from the town, about
  1500 m long for a rise of 350 m, that nothing forbids, with an easy run back to the town. It tries a few each update step, so that the game never
  waits for it. The pointer catches the end it proposes, as it catches a station. Once the player clicks elsewhere, the dashes go away and the
  notes go on with the lift the player draws.
- [GuideNote](../game/src/main/java/com/b3dgs/snowcracy/hud/GuideNote.java) goes where it hides the fewest buttons
  and dashes, close to what it is about. While a tool draws on the map, the clicks go through the note, and it is nearly clear under
  the pointer.
- When a panel hides the place to click, as the town on a small screen,
  [MapFinder](../game/src/main/java/com/b3dgs/snowcracy/viewer/MapFinder.java) moves the map, closer if needed, until it is
  seen. It does so once for each advice, and stops as soon as the player moves the map.
- The cross of the note turns the guide off. The box `rule.guide` of the [automatic rules](#automatic-rules) turns it on again, from the start.
- The guide is hidden while another page is shown (the rules, the budget, the staff, the sound, a resort for sale), and is only for the first resort
  of the player. There is none in the view of the town.
- Whether it is on, and whether the visitors and the town were already seen, is kept on the device in `guide.json`, beside the [saved
  game](#saved-game), for all the games. When this file is missing and the saved game is already played, the guide starts turned off.
- **To add an advice**, add a constant to `Advice` with its texts `guide.<name>` in six languages, and find it in `Guide` from the state of the
  game. Nothing should ask the player to press a button only to go on.

## Saved game

There is one saved game, the one of the area shown, and it needs nothing from the player.
[AutoSave](../game/src/main/java/com/b3dgs/snowcracy/scene/AutoSave.java) writes it when an area opens, every 30 seconds
while something happens, when the application goes to the background and when the game ends. The next start goes on from
there, with the time stopped. The changes made before cannot be undone any more.

- The file is `resort.json`, under the name `snowcracy` in the place the engine gives each system (the storage of the
  browser on the web), with the copy before it in `resort.json.bak`. It holds at most 4 MB, and about 400 kB on a busy
  winter day.
- [SavedGame](../game/src/main/java/com/b3dgs/snowcracy/scene/SavedGame.java) puts together the settings of the area,
  how much was built at the start, the difficulty, the resort of the player, its town and the days. The mountain and the
  summits are not in
  the file: they are generated again. Each class that keeps a state writes it and reads it back beside its fields, with
  `StateWriter` and `StateReader`: the date and the hour, the works, the snowpark, the cross-country skiers, the orders of the player, the weather, the snow, the snow
  made, the money and the visitors. What follows from these (what is open, the queues, the opinions of the day) is computed again.
- A continued game goes on exactly as one that never stopped: the chances of each day are drawn from the seed and the
  date, so there is no state of a generator to keep. `SavedGameTest` compares both, day after day.
- **To add something to the save**, write it under a new name and give the value to take when the name is missing: the
  older files stay readable. Constants are written by name, so renaming one needs the old name to be read too.
  `SavedGame.VERSION` goes up only when an older game would misread the file: it then refuses it. A game takes the oldest
  version that reads it, so that only one on a [mountain made by hand](#mountains-made-by-hand) needs the newest.
- A change of the generated ground, or of the place of the town, makes the saved games of the area unusable: the
  altitude of each station is checked when the file is read.
- A file that cannot be used is copied to `resort-refused.json`, the game starts on an empty area, and the panel says
  `save.refused`. Where nothing can be saved, the panel says `save.off`.

## New game

The player chooses the mountain, how much of a resort stands on it, and how hard the game is (REQ-11, REQ-13, REQ-14).
The screen opens with the settings of the game being played, on the mountain with the next number.

It has two pages. The first one is enough to start: three presets, six folded maps to choose the
[mountain](#mountains-made-by-hand) from, its number with a line that describes it, and how much of a resort is already
built. The second one shows all the settings below, with the same presets above
them. The buttons All settings and Fewer settings, the key N and the button Y go from one to the other, and nothing
chosen is lost.

| Section | Settings |
|---|---|
| Mountain | Number of the mountain (the seed), highest summit from 1500 to 4500 m, steepest slope from 45 to 130 %, flat ground, forest, how hard it is to reach, side the main face looks to |
| Resort at the start | How much of it is already built, from 0 to 100 % |
| Weather | Snowfall, warm and cold spells, dry spells, storms, how much winters differ |
| Lifts | Wear, breakdowns, prices of the repairs and overhauls, how often few workers can be hired |
| Events | How often something happens, how long the troubles last and what it costs to end them |
| Money | Money at the start, building prices, running costs, spending of the visitors, interest of the loans, patience of the bank |
| Visitors | Number of visitors, how hard they are to please, how much a high lift price keeps them away, accidents, queues and snow on the road |

- **Presets.** [Preset](../game/src/main/java/com/b3dgs/snowcracy/difficulty/Preset.java) gives a value to every slider
  of the difficulty and leaves the mountain and the resort alone. Relaxed has steadier winters, more money and kinder
  visitors. Balanced is the usual game, 100 % everywhere. Realistic has uneven winters, tight money, demanding visitors
  and lifts that wear out: a whole resort left to itself then makes much less money. The one in use
  has a yellow edge, and a sentence explains the one under the pointer. After a slider is changed none is in use, and
  left or right goes back to the last one.
- **Mountains.** Each folded map has a small picture of its mountain, painted by the game from the shape of the ground
  before the rivers cut it ([Miniature](../game/src/main/java/com/b3dgs/snowcracy/painting/Miniature.java)). The one of
  the random mountain follows its settings. The one in use has a yellow edge, and a sentence tells the character of the
  one under the pointer. A mountain made by hand sets the sliders of the mountain; another value makes a random one of
  it, and its own value brings it back. Its number changes the winters, the events and the neighbors, not the mountain.
- **Values of the presets**, in percent of the usual game. Balanced has 100 everywhere. A step is 10.

  | Slider | From - to | Relaxed | Realistic | What it multiplies |
  |---|---|---|---|---|
  | Snowfall | 50 - 200 | 120 | 100 | Water of the wet days |
  | Warm and cold spells | 0 - 200 | 70 | 120 | How far a spell goes from the usual temperature |
  | Dry spells | 0 - 300 | 50 | 130 | Share of the dry spells that are long ones |
  | Storms | 0 - 300 | 50 | 130 | Share of the wet days that are storms |
  | Winters differ | 0 - 300 | 50 | 150 | Difference of temperature and of snowfall between winters |
  | Money at the start | 50 - 300 | 150 | 80 | The money of the first day |
  | Building prices | 50 - 200 | 80 | 120 | All that is built, the town, the car parks and the right to build on a free mountain |
  | Running costs | 50 - 200 | 80 | 110 | Pay, shuttles, power, grooming, water, upkeep, offices, torchlight evenings |
  | Spending of the visitors | 50 - 200 | 120 | 100 | Their budget |
  | Interest of the loans | 0 - 300 | 50 | 150 | The 5 % a year |
  | Patience of the bank | 0 - 300 | 300 | 50 | The 120 days of debt |
  | Number of visitors | 50 - 200 | 120 | 100 | Those who think of coming |
  | How hard they are to please | 0 - 200 | 70 | 130 | The weights of the opinion |
  | Weight of a high price | 0 - 200 | 70 | 120 | The effect of the price on how many come |
  | Queues and snow on the road | 0 - 300 | 60 | 130 | What the road loses, and the time lost |
  | Accidents | 0 - 300 | 50 | 130 | The chance of an accident |
  | Wear | 50 - 200 | 70 | 130 | The wear of a day |
  | Breakdowns | 0 - 300 | 50 | 150 | The chance of a breakdown |
  | Repairs and overhauls | 50 - 300 | 70 | 130 | Their prices |
  | Few workers | 0 - 300 | 50 | 140 | The share of the winters with few workers |
  | Events | 0 - 300 | 80 | 120 | The chance of an event |
  | Troubles | 50 - 300 | 70 | 130 | The length of the troubles and the price of their answers |

- **Settings of the random mountain.** At first a summit of 2700 m, a steepest slope of 85 %, flat ground 50 %, forest 50 %, hard to reach
  30 %, facing east. The summit moves by 100 m, the shares and the slope by 5 %.
- **Sliders.** A click or a drag on the line sets a value, the buttons - and + change it by one step and go on while
  they are held. A mark shows the value of the preset, a changed one is in yellow, and a line under the sliders explains
  the one under the pointer. The arrows, or the pad of a gamepad, choose the presets, a mountain or a slider and change it.
- **Buttons.** Start (Enter, button A), a random mountain, the usual settings, and back (Escape, button B, or a click beside the panel). A random
  mountain changes the settings of the mountain only. The usual settings of a mountain made by hand are its own. When the player changed something, or when time passed on a resort
  with lifts, Start asks to be pressed again within 4 seconds, since the resort is lost.
- **Already built.** [Growth](../game/src/main/java/com/b3dgs/snowcracy/resort/Growth.java) keeps a share of the lifts of
  the generated resort, those built first, with the runs that go with them: each lift is reached from the town and has a
  way down, other than a ski route. Lifts that only have one together open together: Cloudmere starts with two lifts at least. The town grows with it, from the village to the
  whole town ([Town](#town)). The money at the start goes from the one of an empty mountain to the
  one of a whole resort ([Budget](#budget)).
- **Difficulty.** Each slider is a [Weight](../game/src/main/java/com/b3dgs/snowcracy/difficulty/Weight.java), a
  percentage of the usual game: 100 % changes nothing. It multiplies values of the rules once, when a game opens, in the
  method `weigh` of the rules. The sliders stay as they are for the whole game, and are in the saved game.
- **To add a slider**, add a constant to `Weight` with its group, its bounds and its values in Relaxed and in Realistic,
  use it in the `weigh` of the rule, and write the texts `weight.<name>` and `weight.<name>.help`. The screen and the
  saved game follow by themselves. Only a rule that exists has a slider.

### Mountains made by hand

Five mountains are drawn by hand, each with its own way to play (REQ-12). They are invented. The game draws them as the
random ones, from numbers in the code: no picture and no file.

| Mountain | Summit | Main face | Character |
|---|---|---|---|
| Honeydale | 2500 m | East | Round hills in a forest, gentle runs, for a first game |
| Cloudmere | 3600 m | North | A village and a lake on a high plain, in a ring of summits. The road climbs to it, and three lifts go down from it |
| Emberhill | 2900 m | West | An old volcano alone in its plain, with gullies and runs on its sides |
| Needlegate | 3400 m | North | Rock needles on both sides of a deep valley, steep runs |
| Sunledge | 2800 m | South | Two sunny high plains over a wall of rock, which the first lifts have to climb |

Their settings on the sliders of the mountain:

| Mountain | Steepest slope | Flat ground | Forest | Hard to reach |
|---|---|---|---|---|
| Honeydale | 60 % | 75 % | 100 % | 5 % |
| Cloudmere | 95 % | 50 % | 20 % | 20 % |
| Emberhill | 80 % | 40 % | 45 % | 5 % |
| Needlegate | 125 % | 20 % | 35 % | 30 % |
| Sunledge | 110 % | 35 % | 60 % | 80 % |

- [Area](../game/src/main/java/com/b3dgs/snowcracy/terrain/Area.java) has the settings of each one, `Reliefs` its
  summits, ridges, high plains, lakes and village, and `Designs` its lifts, its runs, how many ski routes and cross-country
  ski trails it has, and the places of its named summits. Rivers cut the ground as on a random mountain, and the runs find their way on the real slopes from one station
  to the next.
- The start is chosen as on a random mountain, from an empty one to a whole resort: `Growth` keeps the lifts drawn first.
- **To add a mountain**, add a constant to `Area` with its settings, its shape in `Reliefs`, its lifts and runs in
  `Designs`, and the texts `area.<name>`, `area.<name>.help` and `area.<name>.peak.<number>`. `DesignPlannerTest` fails
  when a run has no fair way, a station has no way back to the town, a lift is too long for its type, or a summit is not
  seen. A change of a shape makes the saved games of the mountain unusable. A
  change of its settings does not: a saved game keeps those it was made with, and the next new game takes the present ones.

## Lifts and runs of the player

What the player places is a plan (REQ-21, REQ-25). It is built day after day in the works season
([Works](#works)), and the forest is not cut for it. The rules are in `ResortEditor`, without the engine renderer, and what the pointer does in `Planning`.

| Action | Mouse or finger | Key |
|---|---|---|
| Place a lift, from any end: a click for each point, and a second click on the last one to plan it | Button `tool.lift`, clicks | L |
| Place a run: its top, bends if wanted, then its end | Button `tool.run`, clicks | R |
| Choose the type of a lift, before or after it is placed: suggested, or one of the twelve | Buttons of the types | |
| Choose the level: suggested, one of the four, or a [ski route](#ski-routes) | Buttons of the levels | 0, 1 to 4, I |
| Place snow cannons: one end on a run, then the other along the same run; one click for a snow factory | Button `tool.cannons`, clicks | C |
| Choose the model of snow cannons, before or after they are placed, and how much snow they make | Buttons of the models and of the modes | |
| Place a [cross-country ski trail](#cross-country-ski-trails): its start near a road, the points it goes through, then its start again | Button `tool.nordic`, clicks | G |
| Place a [blasting line](#blasting-lines): a click for each point, and a second click on the last one to plan it | Button `type.blast`, with the types of lifts, clicks | |
| Select a lift, a run, snow cannons, a cross-country ski trail or a blasting line | A click on it without a tool | |
| Remove what is selected; what is built, only in the works season | Button `tool.remove` | Delete, Backspace |
| Undo the last change, back to what is built | Button `tool.undo` | U |
| One step back: the page that is open, the last point, the tool, the selection, the party followed | Right button | Escape |
| Close the page that is open | A click beside it | Escape, or the key of the page |
| Hide or show again [a part of the interface](#parts-of-the-interface) | The small button beside it | |
| Show or hide the figures of the visitors | Button `tool.visitors` | V |
| Show or hide the budget | Button `tool.budget` | B |
| Show or hide the staff | Button `tool.staff` | W |
| Show or hide the [stamp booklet](#stamp-booklet) | Button `tool.stamps` under the panel, from the first lift on | K |
| Show or hide the board of the [ski school](#ski-school) | Button `tool.school` under the panel, from the first lift on, and with the tools of the town | E |
| Show or hide the road, the car parks and the shuttles | Button `tool.access`, or a click on the sign of a car park | P |
| Show the [snowpark](#snowpark), or place it on a run when there is none; back to the mountain from there | Button `tool.snowpark`, or a click on its sign | F |
| Follow a party of skiers, from close enough | A click on it without a tool | |
| Choose the settings of a [new game](#new-game) | Button `tool.new` | N, Y of a gamepad |
| Stop the time, or let it run | Button of the time with two bars | Space, Start of a gamepad |
| Let the time run at the normal, the fast, the super fast or the ultra fast speed | Buttons of the time with one to four arrows | 5, 6, 7, 8 |

- The pointer catches the stations, and the runs for the run tool. The town is caught from farther. The panel under the
  title tells the next step, the measures of what is drawn, and why it cannot be placed.
- A lift crosses no other lift and has no ground more than 60 m above the line between its stations. The rest depends on
  its type ([Types of lifts](#types-of-lifts)).
- A run starts at a station or on another run and ends the same way. The game finds its way down on the real slopes,
  through the bends. Without a level asked it takes the gentlest one the ground allows without a long detour. With one,
  it looks for a way of this level.
- Each level has a sign as well as a color: a disc, a square, a triangle and a diamond, from the easiest to the hardest.
  A [ski route](#ski-routes) has the pole that marks it.
  `GradeSymbol` draws it near the top of each run and in the legend, and the buttons of the levels have it, so the map is
  read without its colors.
- The level suggested is the one of the steepest 150 m: green up to 15 %, blue up to 25 %, red up to 40 %, black above. The player can give another one, and the panel then tells that
  it does not fit (REQ-26). The [visitors](#visitors) do not like it, and hurt themselves more.
- A lift or a run that cannot be reached from the town, or that does not lead back to it, is allowed and has an orange
  mark while it is planned or out of the season. The ends are linked by their place: a run stays when the lift at its top is removed, and is linked again when a
  station comes back there.

A gamepad cannot place anything: it has no pointer. The size of the buttons follows the height of the frame, so they are
small on a phone.

Each button with a text has an icon before it, fainter when the button does nothing now. Its file is found from the key
of the text: `tool.lift` has `images/buttons/tool-lift.png`, so a new button only needs its picture. They are square, over
a clear ground, and drawn by `python3 -I scripts/generate-button-icons.py`: change the script, not the files.

The button under the pointer lights up in 0.1 s (`Hover`), with or without a text, unless it does nothing now or the map
is being moved. Each button draws this light over its plate, so a new kind of button does it too.
The view of the town and the screen of a new game light their buttons the same way, with the - and + of each slider.

A tooltip (`Tooltip`) explains the button under the pointer after 0.5 s, on the map, in the town, in the snowpark and on the
screen of a new game. The next button is explained at once while a tooltip is shown or was within the last 0.3 s. It is a
light paper beside the button, on the side that hides the fewest other buttons and panels, and it says:

- what the button does, in a sentence or two, with the figures of a lift type;
- its key, as printed on the keyboard of the player (`KeyNames`);
- in red, why the button is grey.

With touch, it shows while the finger stays on the button. `TipText` gives the texts: a new button needs `tip.<command>` in the
six languages, and a reason when it can be grey. A test fails for a button without one. Difficulty presets, mountains
and sliders use the help text they already have.

### Parts of the interface

The player hides each part of the interface that stands over the map, the town or the snowpark with a small button beside it
(`Fold`), and brings it back with the button left in its place:

| Part | Its button | What stays |
|---|---|---|
| The buttons of the tools | `FOLD_MENU`, left of the first one | The button with the sign of a list. The keys still work |
| The panel at the top left | `FOLD_PANEL`, left of it | The button with an i. In the town and in the snowpark, the buttons under the panel go with it |
| The snow report, with the legend of the map | `FOLD_REPORT`, after the clocks | The date, the money, the visitors and the buttons of the time |
| The card of the town or of the snowpark | `FOLD_CARD`, left of it | The button with bars |

- What is hidden is the same on the map, in the town and in the snowpark. It is saved for the device in `hud.json`, apart from
  the resort, so a new game keeps it.
- The panel comes back by itself, without its button, for a warning, a debt, a resort for sale and a page the player opens.
  It goes away again after.
- When the tools are hidden, the note of the [first minutes](#first-minutes) points to the button that brings them back.
- **To add a part**, give it a command in `Command.FOLDS`, a `Fold`, and the text `tip.<command>` in the six languages.

A page opened over the map closes with a click beside it: the visitors, the budget, the staff, the road, the stamps, the ski
school, the rules, the sound and the new game. This click does nothing else: it selects nothing on the map behind. A click
between two buttons of a page does not close it. While a tool draws, the clicks stay for the map. With something selected, the click closes the page and the selection stays.
Closing never answers for the player: a click beside an [event](#events) folds its postcard to its strip, without an
answer, and a click beside the screen of a new game goes back without starting one. A new page goes in `hasPopup`, `closePopup` and
`isOnPopup` of the `Hud`.

## Ski routes

A ski route is a way down off the groomed runs, marked with poles and left as the snow falls, for good skiers and snowboarders
(REQ-34, P-91). It is drawn with the run tool and the button `grade.route`, which makes one of a selected run too. It is the last of
the grades (`Grade.ROUTE`), and the game never suggests it.

- **On the map.** A line of yellow dashes on black, under the other runs. Its sign is the pole that marks it, yellow with dark
  bands. The legend has it once there is one.
- **The way.** It goes down steeper ground than a black run. Without a groomed run beside it, a lift may have a ski route alone.
- **Nobody prepares it.** It is never groomed and needs no driver. It has no snow cannons and no [snowpark](#snowpark): a run made a ski
  route loses its cannons. It needs 30 cm of snow to open, half as much again as a run.
- **Avalanches.** Nobody secures it, so it closes with the [danger of avalanches](#calendar-snow-and-opening) of the day: from
  level 4, and from level 3 when its steepest part is over 58 % (30°). The player cannot open it then, and its panel tells its level.
  A [blasting line](#blasting-lines) over the slopes above keeps it open.
- **Money.** It costs 10 Flakes a meter for its signs, against 150 for a run, and nothing for the grooming. Its kilometers count
  in the price of the pass as those of the runs do.
- **Who skis it.** Experts like it as much as a black run, advanced skiers a bit more than a black run, and nearly nobody else
  takes it. Nobody minds that it is not groomed, but accidents are 1.5 times as many as on a groomed run. The torchlight descent never takes it.
- **Ready-made resorts.** Some have one or two, the others none: `SkiRoutePlanner` marks them from the top of a lift to a station or a run, with a
  drop of 250 m or more, only where the ground is steep and mostly free of runs. About half of the random mountains have such ground. Of the
  [mountains made by hand](#mountains-made-by-hand), Cloudmere has two and Needlegate one. A lift is never kept in a resort partly built
  for its route alone.
- **A new work.** What is built as a run is made a ski route, or the opposite, only in the works season. It is then planned,
  paid and built as anything else.

The values are in `operation.json` (`routeDepth`, `routeSteep`) and `budget.json` (`routeMeter`).

## Cross-country ski trails

A cross-country ski trail is a groomed loop on gentle ground, for visitors of its own who need no lift (REQ-35, P-92). The rules are in the
package `nordic` and their values in `season/nordic.json`; `NordicSurveyor` finds the way and `NordicDays` has the days.

- **Placing it.** The button `tool.nordic` asks for a start, then for the points the trail goes through, and a click on the start closes
  the loop. The start is at most 400 m from a road or from the town, as people come by car. Between two points the
  game takes the flattest way, of about 15 % at most, which avoids the runs, the river and the trail itself. A loop has
  1 km at least. The panel tells its length and what a lap climbs.
- **On the map.** A dark green line with the white of the snow between its two tracks, under the runs. Its sign is a white
  skier on a green plate, and the legend has it once there is one.
- **Opening.** It opens by itself in winter with 15 cm of snow on 90 % of it, the same snow as the slopes around. The
  wind, the danger of avalanches and the missing staff close no trail. It is groomed each day.
- **Who comes.** Some people come for the day only to ski there: at most 20 % of those who would come for the runs, half of
  that with 5 km open, and fewer with a bad sky or a bad reputation. They share the road and the car parks with the others. A
  kilometer has room for 120 people a day.
- **Without any lift.** They come on a day when no run is open too. The guests of the town then use the room that is
  left, pay for it, and such a day is no longer a lost one for them. The time does not run fast while a trail is open.
- **Money.** It costs 30 Flakes a meter, paid when its [works](#works) are over. A day costs 10 Flakes to each skier, who
  leaves 5 in the shops, and each open kilometer costs 30 Flakes a day to groom. It is removed in the works season only.
- **Figures.** With k kilometers open, k / (k + 5) of the 20 % come. On a day without any run, the trails give the guests of the town up to 40 points of opinion more, for the share of
  them who finds room. Simulated, two loops of about 200 000 Flakes together bring 80 000 to 160 000 a winter, their care paid.

- **Ready-made resorts.** Some have one or two, the others none: `NordicPlanner` lays loops of about 3 to 5 km where the ground beside a road
  climbs 12 m a kilometer at most, out of the lakes and of each other. About half of the random mountains have such ground. Of the
  [mountains made by hand](#mountains-made-by-hand), Honeydale and Cloudmere have one. A resort partly built has its share of them.

The card of the visitors has the cross-country skiers of the day, and the report of the winter all of them. They are not in the number of
visitors nor in the satisfaction of the others. `Gliders` shows at most 60 of them on the map, one for five people. The guide gives no
advice about them.

## Blasting lines

A blasting line is a light cable on a few pylons that carries no skier (REQ-36, P-95). It passes over the steep slopes above the runs and
drops small charges there, so that the avalanches come down in the morning, before anybody skis, and the runs around stay open. The rules are in
`BlastDays`, their values in `season/blasting.json`; `BlastSurveyor` measures a line and `BlastCover` finds the runs it keeps safe.

- **Placing it.** The button `type.blast` is the last of the types of lifts. Each click places an end or a turn, six at most, and a click on the
  last place plans the line. It has 100 m of cable at least and 2 500 m at most, needs no station, and crosses no lift nor other blasting line. Its pylons are
  320 m apart at most. The game puts a charge where the line passes over 50 % or more, one in 140 m at most, and refuses a line with none.
- **What it keeps safe.** While it is drawn, the runs it would keep open have a pale green halo, and the panel counts them. Those are
  the ski routes, and the runs of 45 % or more that the [event](#events) closes. A run is safe when three quarters of its
  steepest quarter are within 400 m of a charge and not over 40 m higher than it. Several lines count together.
- **Each morning.** From level 3 of the [danger of avalanches](#calendar-snow-and-opening), each built line drops its charges in winter, unless the gusts are over
  90 km/h at its highest point. The runs it keeps safe then open as if there were no danger, and the others stay closed. A run
  the player [keeps closed](#automatic-rules), or that is too icy for the skiers of its level, stays closed.
- **By hand.** With the box "Blast when avalanches threaten" empty ([Automatic rules](#automatic-rules)), a selected line has the button
  `blast.fire`, from level 2 on and once a day. The runs open at once.
- **Money.** It costs 120 Flakes for a meter of cable, and 60 Flakes for each charge dropped. It takes [works](#works) as a lift does, and is removed in
  the works season only.
- **On the map.** A thin dark cable with small pylons and a red mark at each charge. Its sign and the legend are there once there is one.
- **What is seen.** As the day opens, a carrier goes along the cable. At each charge the snow bursts, and where the slope lets
  it an avalanche comes down and stops 60 m before the runs (`BlastEffects`). A line the player uses shows it at once, also while the time is
  stopped. Nothing is shown when the days fly by.
- **Ready-made resorts.** They have none. Some mountains have little to protect: simulated over a winter, one to three lines changed nearly nothing on two
  areas out of four, and on the two others they cut the days of closed runs from 76 to 10 and from 71 to 5.

## Types of lifts

The game suggests a type from the length and the rise of a lift, and the player can ask another one (REQ-28). A lift
its type does not allow is refused, and the panel tells why. The figures are in `LiftType` (REQ-28,
P-08).

| Type | Places | Speed | Skiers an hour | Longest section | Steepest | Middle | Stops at gusts of |
|---|---|---|---|---|---|---|---|
| Covered moving carpet | 1 | 0.7 m/s | 1200 | 400 m | 25 % | straight | 100 km/h |
| Rope tow | 1 | 1.5 m/s | 600 | 300 m | 30 % | turn | 90 km/h |
| Platter lift, detachable | 1 | 3.5 m/s | 900 | 2000 m | 55 % | turn | 90 km/h |
| T-bar | 2 | 3 m/s | 1200 | 2000 m | 50 % | turn | 90 km/h |
| 2-seat wooden chairlift | 2 | 2.2 m/s | 1000 | 1400 m | 100 % | mid station | 55 km/h |
| 3-seat chairlift | 3 | 2.2 m/s | 1800 | 1500 m | 100 % | mid station | 60 km/h |
| 4-seat chairlift | 4 | 2.3 m/s | 2400 | 1500 m | 100 % | mid station | 65 km/h |
| Fast 4-seat chairlift, detachable | 4 | 5 m/s | 2400 | 2500 m | 100 % | mid station | 70 km/h |
| Fast 6-seat chairlift, detachable | 6 | 5 m/s | 3000 | 3000 m | 100 % | mid station | 70 km/h |
| Egg gondola | 6 | 3.4 m/s | 1600 | 2000 m | 100 % | mid station | 65 km/h |
| 12-seat gondola | 12 | 6 m/s | 3000 | 5000 m | 100 % | mid station | 80 km/h |
| Cable car | 80 | 10 m/s | 900 | 5700 m | 150 % | mid station | 75 km/h |

A ski lift and a moving carpet are 80 m long at least, the others 200 m, with an average slope of 5 % at least, or 3 % for a moving
carpet, since the first slopes are nearly flat.

A section goes from one station to the next: a mid station starts a new one, so a lift can be twice as long. The turn of a
ski lift is no station, and its whole length counts. The time to the top is the length divided by the speed.

What a lift can do in its middle comes from its family, `LiftFamily` (REQ-29):

- A ski lift, which pulls skiers on the snow, turns by 30° to 90° around a pulley. Nobody gets on or off there. Its
  track goes up all the way, but for small dips, and passes on no water and no cliff.
- A moving carpet carries skiers and snowboarders, standing, on a belt laid on the ground. It has nothing in its middle:
  after its second point, a click elsewhere does nothing. Its way goes up as that of a ski lift.
- A chairlift, a gondola and a cable car can have a mid station, where skiers get on and off: runs start and end there.
  The line turns there by 30° at most. Cabins bring skiers down from each station to those under it.

The turn and the mid station are drawn with the lift, without a mode of their own (`LiftTool`). After the first two
points, a click elsewhere goes on: the second point becomes the turn or the mid station, one for a lift at most. When the
type or the angle does not allow it, or after the turn, the click does nothing and a red line goes from the last point to
the pointer. The suggested type follows the line: a chairlift or a gondola up to 30°, a ski lift from there to 90°. The
end has a yellow ring: a second click on it plans the lift. A lift placed keeps its line: to change it, it is removed and
drawn again.

For a lift and for a run, a point placed never moves: the next part starts there, and only a step back removes it. Each
part of a run is found between its two points alone (`RunSurveyor`), so what is placed stays the same wherever the pointer
goes. The suggested level is that of the whole run, so its color can still change.

While a lift is drawn, and when one is selected, a card (`DataCard`) shows the picture of its type with its length, the
longest section of its type, its height difference, turn, speed, time to the top, skiers an hour and cost (REQ-28). When
a type is asked and nothing is drawn yet, what is not known is a dash. The size of the card never changes: it always has the same
lines, and `CardText` measures the widest name, and the longest line and highest cost that can be drawn on the area, for
all the lifts and snow cannons in the language of the player. The card takes no click and goes to the other side of the map
when the pointer comes. It stands under the buttons of the tools, or beside them where the display is too low, and has no
picture on a small display.

The cost is that of the two stations, of each meter of line, and of a turn or a mid station, rounded to 1000 Flakes. [The budget](#budget)
pays them. The prices are in `economy/lift-costs.json` (P-09):

| Type | Two stations | A meter | Turn or mid station |
|---|---|---|---|
| Covered moving carpet | 40 000 | 1200 | |
| Rope tow | 15 000 | 60 | 5 000 |
| Platter lift | 150 000 | 250 | 40 000 |
| T-bar | 200 000 | 350 | 50 000 |
| 2-seat wooden chairlift | 500 000 | 700 | 200 000 |
| 3-seat chairlift | 700 000 | 900 | 250 000 |
| 4-seat chairlift | 900 000 | 1200 | 300 000 |
| Fast 4-seat chairlift | 2 200 000 | 1700 | 1 200 000 |
| Fast 6-seat chairlift | 3 000 000 | 2300 | 1 500 000 |
| Egg gondola | 3 000 000 | 2000 | 1 500 000 |
| 12-seat gondola | 5 000 000 | 3500 | 2 500 000 |
| Cable car | 9 000 000 | 5000 | 4 500 000 |

The pictures
`images/lifts/*.png` are drawn by `python3 -I scripts/generate-lift-pictures.py`: change the script, not the files.

The type suggested is the first line that fits:

| Lift | Type suggested |
|---|---|
| Over 5000 m | Cable car |
| From the town with a rise over 330 m, or over 3000 m | 12-seat gondola |
| Over 2200 m | Fast 6-seat chairlift |
| Over 1500 m, or a rise over 450 m | Fast 4-seat chairlift |
| Over 750 m | 4-seat chairlift |
| From the town, up to 400 m and 15 % | Covered moving carpet |
| Up to 300 m and 15 % | Rope tow |
| Up to 55 % | Platter lift |
| The others | 3-seat chairlift |

The moving carpet is for the first slopes of the beginners (P-86). The game suggests it for a lift of 400 m at most that
starts in the town, with a mean slope of 15 % at most and no part above 25 %. It is the slowest lift, so good skiers who have
another one leave it, and each meter costs far more than for a rope tow. Its clear tunnel keeps the wind and the snow
away: it runs in stronger gusts than the others and needs no snow on its way, and it does not tire those on a snowboard. On
the map the tunnel is drawn as wide as a skier (`Tunnel`), and its glass goes over those who are in it (`TunnelPainter`).

Each type has its own symbol on its cable and in the legend, which lists the types of the area only. The cable car, with
its two cabins that go opposite ways, is a symbol too: the lifts themselves do not move, only the [skiers](#visitors) on them.

## Snow cannons

The player places snow cannons beside a run (REQ-64): a line of them between two places of it, or a single snow factory.
The game sets how many there are, from the distance between two of the model. They are built, removed and replaced as
lifts and runs are, and go away with their run. The same place takes one line and one factory. The figures are in
`CannonType` (P-10):

| Model | Distance | Works from | Water an hour | Power | Stops at gusts of |
|---|---|---|---|---|---|
| Air-water gun | 40 m | -4 °C | 3 to 12 m³ | 45 kW | 45 km/h |
| Lance | 40 m | -3 °C | 2 to 15 m³ | 8 kW | 35 km/h |
| Fan gun | 80 m | -3 °C | 5 to 26 m³ | 15 kW | 50 km/h |
| Fan gun on tower | 90 m | -2 °C | 6 to 43 m³ | 23 kW | 60 km/h |
| Snow factory | one for 250 m | any weather | 4 m³ | 180 kW | never |

- **Cold.** The temperature is the wet-bulb one: dry air cools the drops more, so cannons start in milder weather under a
  clear sky than in the rain. They use the least water at their limit and the most at -12 °C. The day is read
  every 3 hours, 3 °C warmer in the afternoon and colder at night, at the altitude of each point of the run.
- **Modes.** Automatic cannons, the choice by default, work by themselves from 1 November to 20 March until there are
  50 cm of snow, fallen and made (REQ-60). The player can ask for full power, up to 120 cm in any month, or stop them, at any
  time (REQ-61).
- **Snow.** A cubic meter of water gives about two of snow, put where it lacks on the part of the run they cover. It
  counts for the opening of the run, lies under the snow that falls and thaws after it. Only the run has it: the ground
  of the map does not change.
- **Water and electricity.** A cubic meter of water costs 1 Flake and a kilowatt-hour 0.15, paid each day by the [budget](#budget) and told at the
  end of the winter. The water never lacks (Q-19).
- **Figures.** The wet-bulb temperature is T - (1 - h) x (7.2 + 0.35 T), with at least 3 for the last part, for a temperature T and a humidity h of 60 % under
  a clear sky, 75 % under clouds, and 95 % under rain or snow. The run is covered on 30 m of width. 15 % of the water is lost, and the snow made weighs 450 kg a
  cubic meter.
- **Balance.** Simulated over six winters on six ready-made resorts with fan guns on all the runs, the runs open on average go from 1 to 69 % in the worst
  winter, from about 50 to 78 % in a usual one, and hardly change in the best ones. They cost 17 to 27 million Flakes, bring 2 to 6 million more a winter with 27 to 121 %
  more visitors, and pay for themselves in 3 to 12 winters.

`Snowmaking` has the rules, which are data in `season/snowmaking.json`. While cannons are drawn and when they are
selected, the card shows their picture, number, length of run and cost, and what one of them can do. The panel tells what
they do today. The cost is that of each cannon and of each meter of run with its pipes, rounded to 1000 Flakes, in `economy/cannon-costs.json`
(P-11):

| Model | A cannon | A meter of run |
|---|---|---|
| Air-water gun | 6 000 | 300 |
| Lance | 10 000 | 250 |
| Fan gun | 30 000 | 250 |
| Fan gun on tower | 45 000 | 250 |
| Snow factory | 650 000 | |

On the map each cannon is a blue dot, and each line has a snow crystal, also in the legend. The pictures
`images/cannons/*.png` are drawn by `python3 -I scripts/generate-cannon-pictures.py`.

## Calendar, snow and opening

A new area starts on the 15 November of the year 1, with the time stopped and the snow of the weeks before. The rules
are in `Season`, in the update step and without the engine renderer: the same area always has the same days. Their
values are data, in the folder `season/` of the resources, which the editor checks:

| File | What it sets |
|---|---|
| `calendar.json` | First day, winter season (1 December to 25 April), works season (the rest of the year), school holidays, closing hour of the lifts, speeds |
| `climate.json` | Temperatures, snow and rain, dry spells, storms |
| `avalanche.json` | How long the fresh snow stays unstable, what the wind, the thaw and the steep slopes add, and the levels of the danger of avalanches |
| `blasting.json` | Danger from which the blasting lines work, by themselves and by hand, their strongest wind, the price of a charge ([Blasting lines](#blasting-lines)) |
| `works.json` | Days of works of each type of lift, of the runs, the trails, the blasting lines and the snow cannons ([Works](#works)) |
| `operation.json` | Snow a run, a ski route and a drag lift need, what makes the runs need the groomers and the work it takes, slope of the ski routes that close first, wind each type of lift runs in |
| `nordic.json` | Snow a cross-country ski trail needs, who comes for it, its room, its prices ([Cross-country ski trails](#cross-country-ski-trails)) |
| `snowmaking.json` | Season and depths of the snow cannons, width and density of their snow, humidity of the air |
| `groomers.json` | What a snow groomer does in a night, its drivers and its price ([Snow groomers](#snow-groomers)) |
| `maintenance.json` | Life of each type of lift between two overhauls, breakdowns and their repairs ([Wear and breakdowns](#wear-and-breakdowns)) |
| `staff.json` | People each type of lift needs, winters with few workers, pay, how the workers live, their first names ([Staff](#staff)) |
| `road.json` | Cars the road takes, what the snow does to it, car parks away from the town, shuttles ([Road access](#road-access)) |
| `events.json` | What can happen by chance, how often, how long, at what price and with what effect ([Events](#events)) |
| `evening.json` | Day, hours, price and wind of the torchlight descent, how long it is seen, how much it pleases ([Torchlight evenings](#torchlight-evenings)) |
| `visitors.json` | People who may come, beds, levels, budgets, what makes visitors happy, accidents |

- **School holidays.** Christmas from 20 December to 3 January, winter from 8 February to 8 March, spring from 5 to 20 April, and summer from 5 July to 31
  August (P-04).
- **Time.** A year has 365 days. The player stops the time, or lets it run at one of four speeds (`Pace`). It never goes
  faster by itself, and no night is skipped.

| Speed | Time | What is seen |
|---|---|---|
| Normal | A day in 24 minutes | The hours, the skiers and the sky |
| Fast | A day in 24 seconds | The same, 60 times faster |
| Super fast | A week in a second | The days fly by: no hour, no skier, the light of the middle of the day |
| Ultra fast | A month in a second | The same |

- **Stops.** The time stops by itself when the winter starts, when it ends, with a report, and when the bank warns or
  closes the resort. When the days fly by, it also stops at each new [event](#events), even when its
  [rule](#automatic-rules) is ticked, and on the first day of a winter with an open run. The panel under the title says why (`Notice`).
- **Days that fly by.** The weather, the openings and the visitors change once a day, at 9:00, and the figures of a day are the same at
  every speed, so nothing is won or lost by flying over it. At a slower speed the hours start again at 9:00 of the day reached. While
  the player places something, the time runs at the normal speed. The figures on the display are refreshed four times a second.
- **Night.** The lifts close at 17:00: nobody waits at them any more, and the skiers end their ride, ski down and go away. Half an hour
  later nobody is left on the runs. They come back from the town at 9:00. Only the torches of a [torchlight
  evening](#torchlight-evenings) come down at night.
- **Clocks.** The hour of the resort is beside the buttons of the time, with a sun or a moon. It is the hour of the
  [sky](#sun-moon-and-light-on-the-map), and the date changes at midnight. When the days fly by, it has dashes instead of an hour.
  Next to it is the real time, from the clock of the system (`WallClock`): it is only shown.
- **Weather.** Each day has a sky, a temperature, water and wind, the same over the area but for the altitude: it is
  colder, wetter and windier up there. Water falls as snow, as rain, or both around the freezing altitude. Bad weather
  comes in spells, some fine spells last two weeks, and a winter may be warm or have little snow. The three next
  days are known, and the forecast is always right.
  - **Temperature.** At sea level it is 14.5 °C on average in a year, 8.5 °C more at the end of July and 8.5 °C less at the end of January. It falls by 6 °C
    for each km up. Warm and cold spells move it by about 3.5 °C, and a day keeps 80 % of the spell of the day before. A whole winter is warmer or
    colder by about 0.8 °C.
  - **Water.** A wet day brings 11 mm at 1500 m on average, from 0.3 to 1.7 times this, and 35 % more for each km up. A winter has more or less of it, by about
    25 %. It is snow up to 0 °C, rain from 2 °C, and both between. Wet spells last 2.8 days on average and dry ones 4.5, but one dry
    spell in five lasts 13 days on average.
  - **Sky and wind.** Two dry days in three are clear (65 %), the others cloudy. One wet day in five is a storm, with 1.7 times the water. Gusts are
    about 25 km/h on a dry day, 38 on a wet one and 75 in a storm at 1500 m, and 30 % stronger for each km up.
- **Snow.** `Snowpack` keeps the depth by altitude, every 50 m, and by exposure. Fresh snow settles, thaws in the warm
  and in the sun, more on the south than on the north, and is washed by the rain.
  - 1 mm of water gives 1.1 cm of fresh snow. It settles by 12 % of the way each day, down to 0.28 cm for 1 mm.
  - A day takes 3.2 mm for each °C over 0, on the mean of the temperature of the day and of the afternoon, 3 °C warmer. Under a clear sky the sun makes it
    0.6 times as much on the north, 0.95 on the east, 1.45 on the south and 1.1 on the west. Each 10 mm of rain wash 1 mm.
  - 45 % of the fresh snow is still fresh a day later. 12 cm of it make powder. A thaw of 4 mm in a day makes a crust for 4 days, until 6 cm of
    fresh snow cover it.
  - A new area has lived 75 days of weather before its first day.
- **Snow by the hour.** `SnowDay` tells how the snow is to ski on at each hour (REQ-53, P-63): powder, packed, hard, icy,
  soft or wet. It is found again from the snow of the morning, the weather, the date and the side of the slope, so it is
  not saved.
  - The frost of the night makes the snow hard, and icy when it had thawed in the last days, unless 6 cm of fresh snow
    cover it. The skiers loosen it, and the sun does it faster: on the east and the south first, on the north last, about noon.
  - Then the sun and the mild air make it soft, then wet. `Sunshine` places the sun for the date and the hour. On a
    fine day of January at -4 °C, the south is soft from 13:00 and wet from 15:00, while the north stays packed. The
    high sun of the spring reaches the north too. Clouds let through 40 % of the sun, and rain wets every side.
  - In the evening what thawed freezes again, if it is cold enough.
  - `SnowDay` counts two things hour by hour from 6:00. The **hardness** starts at 0.2 for each °C of frost of the night, or 0.6 on a crust, for 12 °C at
    most. It loses 1 an hour while the lifts run, and up to 3 more in full sun: over 0 the snow is hard, over 2.4 on a crust it is icy. The **warmth** starts
    under 0 after a frost and adds the temperature of each hour, up to 10 more in full sun and 3 less in the shade under a clear sky: from 7 the snow is soft, from 18 wet.
  - The warmest hour is 15:00, 2 °C over the mean of the day under clouds and up to 4 °C under a clear sky. The sun is that of 45.5° north on a slope of 20°.
  - The opinion of the skiers on the snow and the danger of the ice are the mean of the hours the lifts run, so a day has
    the same figures at every speed.
  - A selected open run tells the side it mostly faces, then the hours its snow changes in the middle of this side, as
    "9:00 hard · 10:00 packed · 13:00 soft". It leaves out what is passed. The snow report has the snow of the hour. When the
    days fly by, both tell the whole day.
- **Grooming need.** Each open run needs the groomers more or less, from 0 to 100 % (REQ-59, P-99). `RunCare` keeps it, and the
  values are in the part `grooming` of `operation.json`.
  - A groomed run starts the day at 0 %. The need then rises little by little until the lifts close: 20 % for the skiers of a day,
    5 % for each centimeter of new snow, 8 % for each millimeter of rain, up to 50 % for a whole day right under the sun, and 5 % for
    each degree over 0 in the afternoon. The sides and the heights so differ: in spring a south side needs far more than a high north one.
  - Each night the [snow groomers](#snow-groomers) go first where the need is the highest, by quarters, then to the easiest runs. The more
    a run needs them, the longer it takes: after a big snowfall they cannot always do everything, and the last runs wait for the next night.
  - A run that is not groomed keeps its need, and adds the next day to it. From 50 % in the morning it is rough. A
    run that opens for the first time is at 50 %. A run closed by the wind or by the player needs more with the weather, without skiers.
  - `RunBadges` draws a badge in the middle of each open run. Its sign is the snow of the hour: a flake for the powder, the
    tracks of a groomer for the packed snow, a slab for the hard one, a crystal for the ice, a sun for the soft one, a drop for the
    wet one. Dots beside it are its skiers ([Visitors](#visitors)). Its gauge fills with the need: green, yellow from 25 %, orange from 50 %, red from 75 %, and from 50 % the edge of the
    badge has this color too. When the days fly by, it is the need of the evening. A ski route has its snow and its skiers only.
  - A selected open run tells its need, its level, and the groomers it takes for a night, at night too.
- **Danger of avalanches.** `Avalanches` gives the level of each day on the European scale: 1 low, 2 moderate, 3 considerable,
  4 high, 5 very high (REQ-55, P-90). It is one level for the whole area, the one of its most dangerous slopes, read on every
  side at 60 and 90 % of the height of the mountain.
  - It counts the snow that is not settled yet: the one of the day, and the one of the days before, of which 70 % is still
    unstable a day later, or half when it does not freeze. Gusts from 30 to 90 km/h add up to 35 % to it. Each millimeter of
    thawed water or of rain counts for 1 cm. The share of the high ground over 58 % (30°) then multiplies it by 0.7 to 1.3.
  - From 10 cm the level is 2, from 34 cm it is 3, from 76 cm it is 4 and from 130 cm it is 5. Under 30 cm of snow on the ground
    nothing slides. Simulated over ten winters on four areas, the levels hold for 23, 41, 29, 6 and 0.5 % of the days.
  - The level closes the [ski routes](#ski-routes), and no groomed run: the steep ones close with the [event](#events) of the same name, which needs level 3. The
    level is never told under 3 while it closes them. A [blasting line](#blasting-lines) keeps the runs under it open.
- **Works.** What is planned is built day after day in the works season ([Works](#works)). What is planned in winter waits for
  its end. What is built can be removed in the works season only, and can no longer be undone.
- **Opening.** Lifts and runs open and close by themselves each day (REQ-60), in winter only, unless the player takes it
  over ([Automatic rules](#automatic-rules)). A run needs 20 cm of snow
  on nine tenths of its length. A drag lift needs 10 cm on its way. Each type of lift stops in its own strong wind. An
  open run is reached from the town by open lifts and runs and leads back to it, or to a gondola, which brings skiers
  down too. A lift that leads to no open run is closed.
- **Dangerous runs.** A run also closes by itself for the day when it is too dangerous for the skiers of the level it is given
  (REQ-87, P-101): it is icy for a quarter of the hours the lifts run, and its steepest part is over what its skiers hold on
  ice, 12 % for green, 21 % for blue, 34 % for red, 55 % for black and for the ski routes (`RunSafety`). On a run the player does
  not groom, with a grooming need of 50 % or more, the ruts that froze in the night count as ice. So a run given a level too easy for its slope closes more often.
  Left open, it is as rough as a run that needs the groomers: more people get hurt there and its snow pleases less.
- **Balance.** Simulated, a ready-made resort has open runs on 100 to 142 of the 146 days of most winters. In a bad one, about one in four, it has 1 to 78.

`SeasonPanel` shows the day at the bottom of the map, on the side away from the town, as the snow report at the entrance
of a resort: the date, the season or the holidays, the money and the visitors, then in large figures the snow at the
highest station and in the town, the runs and the lifts open, the weather of four days with the temperature half way
up, and beside it the danger of avalanches (`DangerSign`): a mountain in the color of the level on the European scale, from green
yellow to red, black with red checks for the highest, with its number in it and its name under it. Under them,
one line has the gusts at the highest station, the share of the sky under clouds, how thick the fog of the valley is, and
the skiers on the mountain now, each with a ski pass: 0 at night and when no run is open. A figure that is not needed at a glance goes to a card instead. The board has one size for a language, that of its
longest texts and largest values, and stands over the legend, which it leaves visible. On a small display it goes to the
other side of the map rather than over the buttons of the tools. Where it stays
beside them, the forecast keeps as many days as there is room for, two at least. A red
no-entry sign marks what is built and closed in winter, and the panel under the title says why once it is selected.

The map shows the snow of the day (REQ-27), from the depth at each altitude and on each exposure:

- Each pixel has a depth that hides it: about 5 cm on a groomed run, 10 cm on grass, more on steep and broken ground,
  and 85 cm on the low rock between the cliffs. A thin snow lets the ground show, and a melting one ends in patches.
  The cliffs never go white.
- The trees have their own snow: 18 cm of fresh snow turn them all white. In the next days most of it falls, some stays
  as long as it is cold, and a thaw or gusts over 70 km/h take it all.
- The picture is drawn again when a change is seen: a few centimeters on a thin snow, a lot more on a deep one.

Open or closed, the runs keep a white band. The far ranges keep their snow in summer.

## Works

Everything the player builds takes some days of the game (REQ-25), and shows how far it is. `WorkRules` has the days and
`Schedule` counts them, one by one when a day ends, so the speed of the game changes nothing.

- **Days.** From 1 to 14 each, so what is planned on the first day of a game is ready for its first winter. A part of a day counts for a whole one:

  | What | Days |
  |---|---|
  | Moving carpet, rope tow | 2, and for every lift 1.5 more for a kilometer of cable. One that only changes takes its days again |
  | Platter lift, T-bar | 4 |
  | 2, 3 and 4-seat chairlift | 5, 6 and 6 |
  | Fast 4-seat, fast 6-seat chairlift | 7 and 8 |
  | Egg gondola, gondola, cable car | 8, 9 and 10 |
  | Ski runs | 2, and 2 more for a kilometer |
  | Ski routes, cross-country ski trails | 1, and 0.5 more for a kilometer |
  | Blasting lines | 2, and 2 more for a kilometer |
  | Snow cannons | 1, and 0.25 more for each |
  | Buildings and roads of the town | From 5 to 14 ([Town](#town)), 2 for a road |
  | Car parks away from the town | 0.9 for 100 places in the valley, 2 on the heights |
  | Cable between two resorts | As a lift, or 2 for a path |

- **Together.** All the works go on side by side: there is no team to share out.
- **Season.** They start in the works season only. Those started when the winter comes go on, and what they build then
  opens. What is planned in winter waits for its end.
- **Money.** The cost is set aside from the plan, and paid when the thing is finished. Until then it can be undone or removed for
  nothing. When something is finished, the changes made before can no longer be undone.
- **On the map.** White dashes cover the part of a lift, a run or a trail that is not built yet, and get shorter each day
  from its start. A small orange bar over each site, a car park and the cable between two resorts too, is filled with the days done. `WorkMarks` draws them.
- **In the town.** A building rises from the ground, with the rest seen through and the same bar above.
- **In the texts.** The panel and the cards tell the days a planned thing will take, then its percentage and the days left (`WorkText`).
- **Snowpark.** Its features are shaped in the next night ([Snowpark](#snowpark)).
- **Saved games.** The days done are saved. What a game saved without them had planned starts at its first day.

## Automatic rules

The game does the daily work by itself (REQ-60), and the player can take each part of it over (REQ-61). The button
`tool.rules` (key A) shows a box for each one, all ticked at the start, but the guide once it is over. An empty box changes nothing by itself: it gives the
player the buttons to decide. `Orders` keeps what is decided, in the saved game too. The orders are kept when the box is
ticked again, and followed again once it is not.

| Box | Ticked | Empty |
|---|---|---|
| Open lifts and runs | [Opening](#calendar-snow-and-opening) | A selected run, once built, can also open anyway: with 5 cm of snow, or when it is dangerous |
| Close dangerous runs | A run [too icy for the skiers of its level](#calendar-snow-and-opening) closes for the day | It stays open, and more people get hurt |
| Groom the runs | All the open runs are groomed | A selected run, once built, is groomed or not |
| Overhaul the lifts | Each lift that could not run the whole next winter is overhauled in summer ([Wear and breakdowns](#wear-and-breakdowns)) | A selected lift, once built, is overhauled before the next winter or not |
| Hire for the winter | The pay goes up by itself when few people look for work, up to 115 % ([Staff](#staff)) | The player raises or lowers the pay, by 5 % from 80 to 150 % |
| Send the shuttles needed | As many shuttles as the people who need one ([Road access](#road-access)) | The player adds or takes away a shuttle, up to 20 |
| Blast when avalanches threaten | Each [blasting line](#blasting-lines) drops its charges in the morning from level 3 of the danger | A selected line drops them when the player asks, from level 2 |
| Torches on holiday Fridays | A torchlight descent and fireworks each Friday of the school holidays ([Torchlight evenings](#torchlight-evenings)) | None, and nothing to pay |
| Go on when something happens | The time goes on when an event starts, and its postcard waits, unless the days fly by | The time stops at each new event |
| Set the lift price | The price follows the open runs | The player raises or lowers the price, by 2 Flakes up to 200 |
| Guide on the map | The [guide](#first-minutes) tells what to do next, until it is over | No guide. The box is the one of the device, not of the saved game |

- **Closing by hand.** Whatever is ticked, a selected lift or run, once built, has two buttons: it opens by itself, or it is kept
  closed until the player says otherwise. It closes at once, and what only it leads to closes with it.
- The wind and the snow under a drag lift are never for the player to judge, and a run still has to be linked with the
  town.
- A run opened with less than 20 cm of snow, or that needed the groomers by 50 % and did not have them, is rough: visitors like
  its snow less and get hurt more often. A run that is not groomed costs no grooming and needs no [machine](#snow-groomers).
- A new price starts with the next day. It is compared with the price the game would set: a dearer one keeps people away
  and makes the others less satisfied, a cheaper one draws more people, up to half as many again, and so longer queues.
- **Balance.** Simulated, the price of the game is close to the one that earns the most. A price 40 % lower earns about the same with a quarter more visitors, and a
  double price earns about a fifth of it. Grooming nothing earns 0.6 million Flakes less a winter, with 4 points of satisfaction less, 9 % fewer visitors and 40 % more accidents.
- Snow cannons have their own modes ([Snow cannons](#snow-cannons)).

The values are in `operation.json`, `visitors.json`, `staff.json`, `road.json`, `blasting.json`, `evening.json` and `budget.json` (P-22, P-23, P-74, P-80, P-89, P-95).

## Wear and breakdowns

Lifts wear, break down, are repaired by themselves, and need an overhaul after some years. `Maintenance` has the rules, once a day
and without the engine renderer. Their values are in `season/maintenance.json`, and the prices in the part `repair` of
`economy/budget.json` (REQ-68, P-50, P-51).

- **Life.** A lift lasts a number of open days between two overhauls: 600 for a drag lift or a moving carpet, 500 for a fixed chairlift, 450
  for the egg gondola, 400 for the others. A day counts for 0.7 with an empty lift, up to 1.5 with a full one, and for
  nothing when the lift is closed. A new lift has its whole life. The lifts there at the start of a game have
  already used up to 60 % of it, each its own part.
- **Overhaul.** It is due when the life left is shorter than a winter. It is done when the winter starts,
  and the lift is then like new. It costs 5 % of the price of the lift, set aside as the works are. It goes on even
  in debt. A lift whose overhaul is late still runs, and breaks down more and more often.
- **Breakdowns.** Each day an open lift may break down: 0.6 % of the days when it is new, five times more at the end of its life.
  The repair is short, 1 or 2 days, or long, 4 to 10 days. A long one is twice as likely at the end of the life, 30 %
  of the breakdowns. The lift stays closed until the end of the repair, and so do the runs and lifts that only it reaches.
- **Cost of a repair.** 500 Flakes and 0.2 % of the price of the lift when it is short, 1.5 % when it is long. It is paid at once,
  in debt too. The budget has one line for the repairs and the overhauls.
- **Same days.** The breakdowns come from the seed and the date, as the weather does: a continued game has the same ones.
- **Figures.** With u the part of the life already used, the chance of a breakdown a day is 0.6 % x (1 + 4 u²), and 30 % x (1 + u) / 2 of the
  repairs are long. The wear of a day is 0.7 + 0.8 x how full the lift is.

`LiftGauges` draws a small gauge near the top of each lift that is built. Its level goes down with the life left: blue, orange
once the overhaul is due before the next winter, and a red gauge with an exclamation mark when it is late. A white wrench on a
red disc takes its place during a repair. The panel under the title tells the lifts under repair with the days left, three at most,
and how many overhauls are planned with their cost, or how many are due when the player decides. A selected lift tells its own life left.
The report of the winter tells the breakdowns and the days lost.

## Staff

The resort hires people for the winter: those who run the lifts, and those who drive the groomers. `Staff` has the rules,
`Roster` lives their days one by one, `Labor` tells how many people look for work, and `Operation` shares those who are there, once a day and without the
engine renderer. The values are in `season/staff.json` (REQ-67, P-74 to P-76).

- **People wanted.** Each lift needs a crew, from 2 people for a moving carpet or a rope tow to 9 for a gondola, and each [snow groomer](#snow-groomers) needs
  2 drivers, one for each half of the night: 5 km of runs each in a usual night. A whole resort needs about 70 to 110 people.
  A lift needs:

  | Lift | People |
  |---|---|
  | Moving carpet, rope tow | 2 |
  | Platter lift, T-bar | 3 |
  | 2-seat and 3-seat chairlifts | 5 |
  | 4-seat chairlift | 6 |
  | Fast chairlifts | 7 |
  | Egg gondola, cable car | 8 |
  | 12-seat gondola | 9 |

- **Hiring.** They sign when the winter starts, for all that is built or being built, and leave at its end. They are paid each day of the
  winter, whatever is open: 90 Flakes for the lifts and 110 for the groomers, at the usual pay.
- **Few workers.** Four winters in ten have too few people: 60 to 95 % of those wanted come at the usual pay. The others have
  enough, and some would even come for less. The first winter of a game always has enough. The next winter is known as
  soon as the last one is over. 12 people for the lifts and 2 drivers live there and always come, so a small resort never
  lacks anybody.
- **Pay.** A pay 10 % higher brings 15 % more people: those found are those who look for work x (1 + 1.5 x the raise). The game raises it by itself up to 115 %, which is not enough in the worst
  winters. The player who takes it over can go up to 150 %, or down to 80 %. In winter it can only go up, and those it
  brings come the next day.
- **Too few people.** Each day the lifts that close the fewest runs with them stay closed, until the others have their crew.
  A lift stopped by the wind, a breakdown or an order of the player leaves its people to the others: closing one is the
  way to choose. Without enough drivers, or with tired ones, the groomers do fewer kilometers: the runs that [need it most](#calendar-snow-and-opening) first, then the easiest, and the last ones stay as they were.
- **Each worker.** Everybody has a name, a skill, a form, a mood and a salary, which change day after day (P-76):
  - **Form.** A day of work takes some and a night gives a part back: about 85 % as planned, and down to 65 % when they do
    the work of others. A day without open lifts rests everybody.
  - **Skill.** A newcomer has 35 to 85 % of it, those who live there 10 % more, and each day of work teaches a little.
  - **Mood.** It follows the pay and the form, and differs from one to another. The visitors feel it: the opinion of a day
    goes up or down by up to about 5 %.
  - **Salary.** The pay of the trade, and 3 % more for each winter already done, up to 15 %.
  - **Days off.** 3 to 5 % of the people are off on a day: sick, for the family, for another reason, or hurt, which lasts longer. Tired
    people are off more often. Never more than 12 % of a trade, or one person, are off together.
- **Work of a day.** Good people in form do more. Each one can do up to 15 % of the work of others, which tires much more,
  so some missing people close no lift at first. A few days in a winter, a lift stays closed even with everybody hired.
- **Figures of a life.**
  - The work of somebody is 0.7 + 0.25 x skill + 0.1 x form.
  - A night gives back 10 % of the form that is missing. A day takes 1.5 % x the load to the sixth power, a load of 1 being the work
    planned: a little too much work is nothing, a lot of it wears people out.
  - A day of work teaches 0.4 % of the skill that is missing.
  - The mood goes 5 % of the way each day to 70 % + the raise over the usual pay + 0.8 x (form - 85 %), and 10 points more or less with
    the character of each one.
  - The chance to be off is 1 % + 6 % x the form that is missing. Half are sick, a fifth have a family reason, a fifth another one, and a tenth are hurt. It lasts 1 to
    4 days, or up to 8 when hurt.
  - 60 % x the mood is the chance to come back the next winter.
- **Coming back.** Those who live there come back each winter, and about 4 in 10 of the others, more with a good mood. They keep their
  skill, and make a winter with few workers easier.
- **Missing people.** The visitors wait longer: the opinion of the day loses 0.8 % for each 1 % of the people missing.
- **Links.** The cable between two resorts keeps its own small crew, paid when it runs. Each resort of the player hires its own people, and
  the same winters are hard for all of them.
- **Balance.** Simulated over six winters on six ready-made resorts with the automatic pay, few workers cost 0 to 2 % of what they
  earn, and more only on a resort that earns nearly nothing. Always paying the least loses 1 to 11 % on all of them, with 5 to 11 % fewer visitors and 9 to 15
  points of satisfaction less.

The panel under the title tells the coming winter when few people look for work, and in winter who is missing and how many lifts are closed
for it. A closed lift and a run that is not groomed say why once selected. While the player chooses the pay, the
pages of the rules and of the staff tell what it costs and how many people it brings. The report of the winter counts the days of
the lifts closed without staff.

The button `tool.staff` opens the card of the staff: a line for each worker, with a gauge for the form, the skill and the
mood, the pay of a day and what they do today, under a line for the average. Those who are off are first. It only shows:
nobody has to be managed one by one.

## Snow groomers

The runs are groomed at night by the snow groomers the player owns (REQ-73, REQ-74). `Fleet` has the machines and the rules, `RunCare` shares the
runs of a night between them, and the values are in `season/groomers.json`, in the part `grooming` of `season/operation.json` and in `town/town.json`.

| What | Value | File |
|---|---|---|
| Slopes a machine grooms in a usual night | 10 km | `groomers.json`, `reach` |
| The same after a big snowfall, all the runs needing it by 100 % | 6 km | `operation.json`, `least` and `work` |
| More work on a run steeper than 40 %, the limit of a black run | 30 % | `operation.json`, `sheer` and `slower` |
| Places in a garage | 3 machines | `town.json`, `capacity` of `groomer_garage` |
| Drivers of a machine, one for each half of the night | 2 | `groomers.json`, `drivers` |
| Price of a machine, paid at once | 350 000 Flakes | `groomers.json`, `price` |
| What a machine sold gives back | Half of its price | `groomers.json`, `resale` |
| Price of a garage, and its works | 600 000 Flakes, 8 days | `town.json` |
| Upkeep a year of a machine and of a garage, 3 % of their price | 10 500 and 18 000 Flakes | `budget.json` |
| Cost of a kilometer of work | 160 Flakes | `budget.json` |

- **Machines needed.** The kilometers of the runs built, divided by 10 and rounded up. The ski routes do not count, nor the runs the player
  does not want groomed. The garages are the machines divided by 3, rounded up:

  | Slopes | Machines | Garages |
  |---|---|---|
  | 10 km | 1 | 1 |
  | 30 km | 3 | 1 |
  | 60 km | 6 | 2 |
  | 100 km | 10 | 4 |

- **Why 10 km.** A machine grooms at about 10 km/h. Each pass makes 5 m of new width, so a slope 30 m wide takes about 6 passes, and 1 km of it
  36 minutes. That is 13 km in the 8 hours of a night, and about 10 km without the ways from a slope to another and the turns. Large real resorts have
  about one machine for 14 km.
- **Work of a night.** A kilometer of run is worth `0.5 + 1.15 x need` kilometers of a usual night, where the need goes from 0 to 1
  ([Grooming need](#calendar-snow-and-opening)), and 1.3 times as much on a steep run. At 43 % it is 1, a usual night. At 100 % it is 1.65: 10 km become 6.
  The groomers do `machines x 10` of these kilometers, or less when drivers are missing or tired ([Staff](#staff)).
- **Automatic.** The machines go out by themselves each night of the winter, where the need is the highest (REQ-60). The player only decides how many
  there are. The exact number leaves 7 to 9 % of the open runs rough, most of them after a snowfall, and one more machine 2 to 4 %.
- **Buying.** In the town, `groomer.buy` buys a machine when a garage has a place and there is enough money. It works from the next night, with its drivers as soon
  as they are hired. `groomer.sell` sells one, once a garage of groomers is selected. A garage cannot be removed when its machines have no other place.
- **At the start.** An empty mountain has one machine in a garage, enough for its first 10 km. A resort that is built, or a game saved before there were any
  machines, has those its runs need and a spare one, with their garages, for free.
- **Told to the player.** The card of the town has the price of a machine, those needed and those owned with the places. The card of the resort has the machines and
  how many are missing. A run that stays rough because nobody had the time says so, and tells when there is no machine at all.
- **Balance.** Simulated over five winters on six ready-made resorts, a resort has 0.6 to 1.1 million Flakes less than without this rule, for the
  upkeep of the machines and the work on steep runs, while it earns 7 to 30 millions. The visitors stay as many.

**On the map.** `GroomerEffects` shows them at work at night, and changes nothing in the game. One machine is seen for each one that has
runs to groom this night, so as many as the player bought when there is work for all.

- They leave the town one after the other from 18:00, or from 22:00 on a [torchlight evening](#torchlight-evenings), and go home once their runs are done, 4 hours
  later with little work and 8 hours later with a full night. `WayMap` finds their way: along the runs, always to the nearest one left, and along a lift only where no run goes. At most 35 % of the time is spent on the way.
- They follow each run 5 times side by side, and only once from the fast speed on, where the eye could not follow. The fresh snow shines behind them
  for 2 hours. The lamps light the snow before the machine, and an amber beacon flashes.
- They are seen only in winter and at night, not when the days fly by. What they groom on the map is what is smooth in the morning.

The pictures `images/groomers/*.png` are drawn by `python3 -I scripts/generate-groomer-pictures.py`: change the script, not the files.

## Events

Unexpected things happen in winter, good and bad, beside the weather and the breakdowns. `Events` has the rules, once a day
and without the engine renderer, and `ResortPlace` tells what is possible in the resort. The values are in
`season/events.json` (REQ-69, P-68, P-69).

| Event | When it can happen | Left alone | With an answer |
|---|---|---|---|
| Rocks on the road | Thaw in town | 3 to 5 days with half of the day visitors, 7 in 10 of those who stay, and half of the [road](#road-access) closed | 8 in 10 come, and the road is clear the next day |
| Danger of avalanches | Snow on a day of [level 3](#calendar-snow-and-opening) or more, a run of 45 % or more could open | These runs are closed for 2 to 4 days, but those a [blasting line](#blasting-lines) keeps safe | They open the next day |
| Power cut | Storm | All the lifts and cables stop for 1 to 3 days | Generators run them |
| Strike | School holidays, 4 lifts or more | 4 to 8 days with fewer and less satisfied visitors | Over the next day |
| Winter flu | January and February, many visitors | 6 to 10 days with fewer and less satisfied visitors | Almost nothing is felt, 3 days at most |
| Dear electricity | Hard frost, 4 lifts or more | The electricity costs twice as much for 12 to 21 days | The price is the usual one |
| Everyone watches you | Fine day on powder | More visitors for 5 to 9 days | |
| Help from the region | Less than 1 million Flakes | 600 000 Flakes | |
| A travel magazine | Visitors | Nothing | 5 days later, more visitors and a better reputation if they are 60 % satisfied, else fewer and a worse one |
| A ski race | A steep run could open | Nothing | 12 days later, a crowd for 3 days, 80 000 Flakes and a better reputation if a steep run is open |
| A film team | An open run | Nothing | 90 000 Flakes 3 days later, and less room for the skiers for 3 to 5 days |
| A concert in the snow | Visitors | Nothing | 9 days later, a crowd for 2 days and 60 000 Flakes, unless there is a storm |
| School classes | No school holidays for 3 weeks | Nothing | 6 days later, full beds for 10 to 14 days |

The figures of each one. A larger weight comes more often. People are the day visitors, then those who stay; the opinion is that of the day; the reputation is in points.

| Event | Weight | Price of the answer | Left alone, or a success | With an answer, or a failure |
|---|---|---|---|---|
| Rocks on the road | 2 | 40 000 | People x 0.5 and x 0.7 | People x 0.8 and x 0.9 |
| Danger of avalanches | 3 | 15 000, and 1 000 a lift | Steep runs closed | |
| Power cut | 2 | 20 000, and 6 000 a lift | Lifts stopped | |
| Strike | 2 | 30 000, and 8 000 a lift | Day visitors x 0.7, opinion x 0.7 | |
| Winter flu | 1.5 | 50 000 | People x 0.8 and x 0.6, opinion x 0.85 | Opinion x 0.95 |
| Dear electricity | 1.5 | 10 000, and 9 000 a lift | Electricity x 2 | |
| Everyone watches you | 2 | | People x 1.6 and x 1.25, reputation + 2 | |
| Help from the region | 4 | | 600 000 Flakes | |
| A travel magazine | 1.5 | 25 000 | People x 1.3 and x 1.3, reputation + 6 | People x 0.85 and x 0.85, reputation - 5 |
| A ski race | 1.5 | 120 000 | People x 1.9 and x 1.2, 80 000 Flakes, reputation + 5 | Reputation - 3 |
| A film team | 1.5 | | 90 000 Flakes, opinion x 0.88 | |
| A concert in the snow | 1.5 | 150 000 | People x 2.2 and x 1.3, 60 000 Flakes, reputation + 3 | Reputation - 1 |
| School classes | 1.5 | 60 000 | Those who stay x 1.8, opinion x 0.96 | |

In the first table, a thaw is over 2 °C in the town and a hard frost under -5 °C, visitors are more than 100 people, and many of them more than 300. Fine powder is a
clear sky with powder at the highest lift for most of the day.

- **One at a time.** All the resorts of the player live the same event, and the first one pays. On a day without any,
  one starts with 12 % of chance, among those that are possible; then five quiet days follow. The last five do not come back. It
  makes 6 to 7 a winter. The chances of a day come from the seed and the date: a continued game has the same ones.
- **An answer is never needed.** A trouble goes its own way and ends by itself. A proposal without an answer for 7 days is
  gone. An answer is paid at once, with money that is not set aside for the works.
- **Balance.** Simulated over four winters on six ready-made resorts, a resort that never answers earns about 5 % less
  than one without any event. One that always accepts earns as much as without them, with 2 to 5 % more visitors.
- **Money.** The budget has a line for what the events bring and one for what they cost.

`Postcard` shows it on the map and in the town, under the buttons at the left: a picture, what it means, how long there is, and the
two answers with the price of the first. It opens by itself when there is something to answer or something new, never over the
buttons, and folds to a strip with its title. A click on the paper folds or opens it, and a click beside it folds it. While the player draws, or without room, there is the
strip only. The card has one size for all the events. The pictures are made by `scripts/generate-event-pictures.py`.

To add an event, add a constant to `EventType`, its values in `events.json`, when it is possible in `ResortPlace`, its
picture, and its texts `event.<name>`: the title, `.text`, and `.act` and `.acted` for a trouble or `.done` and `.failed` for a
proposal. An effect that is not one of `Effect` is read with `Events.isActive` where it applies, as the power cut is.

## Torchlight evenings

Each Friday evening of the school holidays in winter, skiers and snowboarders come down to the town with torches, then there
are fireworks over it (REQ-54, P-89). The rules are in the package `evening`, without the engine renderer, and their values in
`season/evening.json`.

- **Way.** The torches leave at 20:00. They take the longest way down to the town along the open runs: no run is added above
  once it has 3 km. A black run is taken only when there is no other way. When no open run reaches the town, they come down to
  the nearest place one leads to. The fireworks go from 21:00 to 21:45.
- **When there is none.** Gusts over 50 km/h at the start of the way cancel the evening, and the snow report says so. There is
  none either without an open run, without the money for it, or when its [rule](#automatic-rules) is unticked.
- **Money and visitors.** An evening costs 8 000 Flakes, weighed by the slider of the running costs and paid with the
  events. Those who sleep in the town get back a quarter of what their day lacked.
- **Time.** The evening lasts 30 s at least for the player. The fast speed slows down for it
  each time, and the two others, where the days fly by, for the first evening of a winter only. A click
  on a speed meanwhile goes on with the day. `EveningWatch` does it, and a saved game keeps the last evening shown. The
  time does not slow down in the snowpark, nor for the descent in the town, from where it is not seen.
- **Snow report.** It tells the hour of the torches from the morning, then what goes on.
- **Balance.** Simulated over six winters on six ready-made resorts, 4 to 9 evenings are held in most winters, and 0 to 3 in one with little snow.

`EveningEffects` shows it, and changes nothing in the game. The night is darker, so that the lights shine. 24 to 64 torches, more with more
people in the town, come down in two lines that cross each other, and wait for the fireworks in a bow at the bottom. From near,
each one is held by a skier or a snowboarder. The rockets open in four ways (`ShellKind`): balls, golden willows, rings and white glitter, faster at the end.
They light up the mountain, and the town too when it is the one on the display. No skier is on the runs meanwhile. The
pictures `images/evening/*.png` are drawn by `python3 -I scripts/generate-evening-pictures.py`: change the script, not the files.

## Weather on the map

`WeatherEffects` shows the weather of the day over the map (REQ-46). It changes nothing in the game.

| Weather | What is seen |
|---|---|
| Snow, rain | Flakes over the high ground and drops over the low one, both around the freezing altitude, as many as the water of the day |
| Wind | Only at the heights where the gusts pass 33 km/h, whole from 60 km/h: long strokes, bands of snow that run over the white ground, plumes behind the near ridges that are white. The flakes and the drops lean, the clouds go faster |
| Fog | It fills the valley on a day without snow or rain, with gusts under 16 km/h and less than 14 °C at sea level |
| Clouds | They cover the sky, and hide the summits when it snows or rains, lower and darker in a storm |

- Each effect is where it happens: the wind is the one of the altitude of the ground (`Weather.getGusts`), the one that
  closes a lift, so a summit can be in the wind above a calm town, or in the sun above the fog.
- The fog, the clouds and the blowing snow are on the mountain, under the runs, the lifts and the names, and a thinner part
  of them is in front, so a lift goes into the fog and is still read. The snow, the rain and the strokes of the wind are in
  front of them and of the skiers, under the marks of the player, the panels and the buttons.
- In the town and in the snowpark, the snow, the rain and the wind are those of the altitude of the place.
- While the player places something, only 35 % of the weather is left, but for the sky. It goes on while the time is
  stopped, and follows a change of the days in about a second. When the days fly by, the weather of one day is shown for four
  seconds, then the one of that moment, and it changes in about two seconds: each is read, and nothing blinks.
  As soon as the time slows down or stops, the weather of the day reached comes.
- The flakes and the drops keep their size and their speed at every closeness, and go with the map when it is dragged.
- `Elevations` measures how high and how far the ground of each pixel is, once for a size of the display. The graphics card
  draws the fog from it in one picture (`shaders/fog.frag`), so no tile is painted again. `Ridges` marks the places beside a near
  ridge, the only ones where the shader looks for a plume: on a browser without a graphics card, looking for them everywhere
  stops the page. The fog comes in the second frame of the map, since its shader is prepared when it is first drawn.
  The renderer without a graphics card shows no fog and no cloud. What falls is the precipitation of the
  engine.

`images/weather/*.png` are drawn by `python3 -I scripts/generate-weather-pictures.py`: change the script, not the files.

## Avalanches on the map

`AvalancheEffects` shows avalanches on the steep slopes (REQ-57, P-94). They change nothing in the game: nobody is caught, and nothing is
damaged or closed by them. The [danger](#calendar-snow-and-opening) of the day alone closes the ski routes. Those set off by the
[blasting lines](#blasting-lines) come on top of them.

- **How many.** From the danger of the day, between 9:10 and 16:30, always at the same minutes of the same day of an area:

  | Danger | 1 | 2 | 3 | 4 | 5 |
  |---|---|---|---|---|---|
  | Avalanches a day, on average | 0 | 0.3 | 1.7 | 4 | 7 |

- **Where.** `SlideFinder` reads the ground once for each size of the display. The snow breaks over the forest, on a slope of 58 to 88 % (30 to 41°)
  that the player sees, with 40 cm of snow. It follows the way down for 450 to 1 700 m, until the ground is flat, or has under 15 cm of
  snow. Each one stays 190 m away from the lifts, the runs and the cross-country ski trails, also from those only planned. A mountain with no such
  slope shows none.
- **What is seen.** A line opens where the snow breaks, a cloud of powder comes down in 4 to 8 seconds of the player whatever the speed, and
  settles. Its track and its heaps of snow stay, and fade in a day and a half. An avalanche is wider with more danger. At most three come
  down at once. They are under the runs, the lifts and the names, in the light of the hour.
- **Speeds.** There is none when more than a day passes in 5 seconds, as nobody could follow it: those on the map fade in a third of a
  second. They stop with the time. A saved game does not keep the tracks.
- **Sound.** A far crack and a low rumble (`Effect.AVALANCHE`), once in 5 seconds at most.

`images/avalanche/*.png` are drawn by `python3 -I scripts/generate-avalanche-pictures.py`: change the script, not the files.

## Sun, moon and light on the map

`DayEffects` shows the hour over the map (REQ-47), the one of the clock (`DayHours`). It changes nothing in the game.

- **Hours.** A day of the game goes from nine in the morning to the next one, so the time always stops in the morning
  light. All the hours last the same, by day and by night.
- **Sun.** `Heavens` places it from the date and the hour, at the latitude of the Alps: it rises in the east and sets in
  the west, lower and shorter in winter. The sky of the map is the half turn in front of the viewer. The first areas look
  at the east, so the viewer looks at the west: the sun comes in on the left at noon and sets behind the summits. The
  morning sun is behind the viewer, and only its light is seen.
- **Moon and stars.** The moon goes round in 29.5 days, with its phase turned to the sun, and the stars turn around the pole.
- **Light.** Each slope is lit from where the sun is, warm when it is low. The last light is on the summits, then the night
  is blue, clearer under the moon. Clouds soften it. The fog, the snow and the rain take the same light. In the middle of the
  day the map keeps the colors it is painted with. The runs, the lifts, the names and the skiers always do.
- **Speeds.** The sun and the moon follow the clock at the normal and at the fast speed, and the nights are whole. When the days fly
  by, the sky stands still and the light eases to the one of the middle of the day, so that day and night never flash. It eases
  back once the hours are lived again.
- While the player places something, only 35 % of the night is left.
- The graphics card draws the light and the sky in two pictures (`shaders/light.frag`, `shaders/sky.frag`) from
  `Elevations`, so no tile is painted again. The renderer without a graphics card always shows the middle of the day.

## Visitors

Skiers come by themselves (REQ-50, REQ-60). They are parties: a family, a couple, friends or somebody alone. Each party
has a level, a size, a budget a day, a stay and a satisfaction, and its people are on skis or on a snowboard, their own or
rented. The rules are in
`Visitors`, in the update step and with the random numbers of the area. Their values are in `season/visitors.json`
(P-12, P-14).

- **Who comes.** Some come for the day, mostly on Saturday, on Sunday and in the holidays, and fewer when the sky is
  bad. The others stay, most of them for a week from Saturday to Saturday. The [road](#road-access), the places to park and the beds of the
  [town](#town) limit both. Nobody new comes for the runs on a day when none is open. More kilometers of open runs draw more
  people. Each level counts the runs it likes, so a resort of black runs draws few beginners.
- **Where they ski.** `Trails` is the network of what is open and `Traffic` sends each level on it. Skiers choose what
  fits them and avoid the long queues. A lift never carries more than its skiers an hour: beyond, the queue grows, up
  to 40 minutes.
- **What they think.** `DayJudge` gives each party an opinion of its day, from nine things: the level of the runs,
  their variety, the queues, the snow, the weather, the price of the lifts, the services of the town, the way to come and the
  room in the [snowpark](#snowpark). One bad thing
  is enough to spoil a day, and a day when all is closed is a very bad one, unless there are [cross-country ski trails](#cross-country-ski-trails). The satisfaction of a party is the mean of
  its days.
- **Skis and snowboards** (P-84). About one visitor in five is on a snowboard, more among friends and fewer in families, and one party can
  have both. In this document, to ski is to go down on either. On a snowboard the lifts that pull people on the snow are
  tiring, up to 4 tenths of the opinion of a day with no other lift, with the complaint `reason.drag`, and hard or icy snow
  is worse: `Boarding` has both.
- **Renting** (P-85). The better they ski, the fewer rent. The rental shops of the [town](#town) have equipment for a number of
  people. Those who stay for the longest are served first. Those who find nothing lose a part of their day, with
  the complaint `reason.rental`.
- **Learning** (P-87). Some of those who stay take lessons ([Ski school](#ski-school)). Who finds no place loses a part of the day, with
  the complaint `reason.school`; a lesson pleases, and a badge makes the pupils proud.
- **Riding** (P-88). Some of them like the [snowpark](#snowpark), more on a snowboard and among the good ones. When it is open and suits them,
  it pleases them. Without room they complain, with `reason.park`.
- **A wrong level** (REQ-26). Skiers choose a run by the level the player gave, then ski the real one. A run harder than
  it says costs satisfaction and brings more accidents, as icy snow does.
- **Crowding** (REQ-58, P-100). `DayCrowding` tells how crowded each open run, each open lift and the snowpark are, and the values are in the part
  `crowding` of `visitors.json`.
  - A run has a number of skiers by hectare, the mean of its length on a width of 30 m. It suits 70 of them when its real level is
    green, 45 blue, 30 red, 15 black and 8 for a ski route. A lift is as full as its seats, and the snowpark as its places.
  - Up to a third of that is quiet, up to two thirds moderate, then busy, and beyond all of it too crowded. A lift is too crowded when its
    queue reaches 10 minutes.
  - Too many skiers bring more accidents: twice as many as a place suits double them, up to 3 times. It changes nothing else.
  - `CrowdSign` shows it on the map as skiers seen from above: one, three or five dots, then nine white ones on red. It is on the badge of each run, beside the
    gauge of the wear of each lift, and under the sign of the snowpark. It is the crowd of the whole day, and nobody is there at night. Without skiers there is no sign, and the badge of the run and the gauge of the lift are smaller.
  - A selected run tells its skiers by hectare among those it suits, and what too many of them change. A selected lift tells the seats taken.
- **Reputation.** The satisfaction of those who go home changes the reputation of the resort, from 0 to 100 %, and the
  reputation changes how many come next. It starts at 50 %.

The figures, in `visitors.json`:

- **The market.** At most 3000 people think of coming for a day, and 6000 of staying, or 35 % of these out of the school holidays. 15 % of the day visitors
  come on a weekday, 60 % on a Saturday, all on a Sunday and 50 % on a weekday of the holidays. The sky leaves 100 % of them when it is clear, 70 % under clouds,
  35 % on a wet day and 10 % in a storm.
- **How many come** is the market x the draw of the runs x the renown x the effect of the price:
  - The draw is the mean over the levels of k / (k + 12), where k is the kilometers of open runs that the level likes.
  - The renown is 0.4 + 1.2 x the reputation, so 1 at 50 %.
  - The effect of the price is p to the power -0.8, and 1.5 at most, where p is the price divided by the one the game would set.
  - On a Saturday the beds fill by 90 % of what is free and wished, and three parties in four stay a week. The other days it is 6 %, for 2 to 6 days.
- **The levels.** The tastes say how much a level likes a run, from 0 to 1:

  | Level | Share | Green | Blue | Red | Black | Ski route | Speed | Rent | On a snowboard | Lessons |
  |---|---|---|---|---|---|---|---|---|---|---|
  | Beginner | 25 % | 1 | 0.45 | 0.05 | 0.005 | 0.001 | 2.5 m/s | 85 % | 18 % | 50 % |
  | Intermediate | 40 % | 0.5 | 1 | 0.55 | 0.05 | 0.01 | 4 m/s | 50 % | 20 % | 12 % |
  | Advanced | 25 % | 0.25 | 0.7 | 1 | 0.6 | 0.7 | 5.5 m/s | 25 % | 24 % | 6 % |
  | Expert | 10 % | 0.12 | 0.4 | 0.85 | 1 | 1 | 6.5 m/s | 12 % | 22 % | |

- **The parties.** A budget is 60 to 260 Flakes a day for each person, small ones more often, x the one of the party, and x 0.7 for those who come for the day:

  | Party | Share | People | Budget | On a snowboard |
  |---|---|---|---|---|
  | Family | 40 % | 3 to 5 | x 0.75 | x 0.6 |
  | Couple | 25 % | 2 | x 1.15 | x 0.9 |
  | Friends | 20 % | 3 to 6 | x 1 | x 1.6 |
  | Alone | 15 % | 1 | x 1.1 | x 1.2 |

- **On the slopes.** 75 % of the people ski at the same time. They choose a way by the square of its taste, divided by 1 + the queue / 10 minutes. A
  full lift has 3 minutes of queue, before those that are too many.
- **The opinion of a day** is a product: each thing has a mark from 0.05 to 1, to the power of its weight. One very bad mark is thus enough to spoil the day.

  | Thing | Weight | Mark |
  |---|---|---|
  | Price of the lifts | 0.25 | The price of the game / the price paid, 1 at most |
  | Level of the runs | 0.22 | The mean taste of the runs skied, x 0.6 on a run harder than it says |
  | Queues | 0.22 | 1 / (1 + (minutes / 10)²) |
  | Weather | 0.16 | Clear 1, clouds 0.85, wet 0.6, storm 0.3, and 0.04 less for each °C under -12 °C half way up |
  | Services of the town | 0.15 | The share of the needs covered: meals count for 3, food shops 2, leisure 2 |
  | Way to come | 0.15 | 1 / (1 + (minutes lost / 45)²) |
  | Variety | 0.13 | 1 - exp(-k / (5 + day of the stay)), for k kilometers that the level likes |
  | Snow | 0.12 | Powder 1, packed 0.9, soft 0.8, hard 0.75, wet 0.55, icy 0.45, x 0.6 on a rough run |

  Other things multiply it: 0.6 without equipment to rent, 0.75 without a place in a class, 0.88 without room in the snowpark, and on a snowboard 0.6 with
  drag lifts only, 0.94 on hard snow, 0.95 on wet and 0.8 on icy snow. A lesson gives back 12 % of what the day lacked, and a badge half of it.
  A day when all is closed is 15 %. The complaint is the thing that costs the most.
- **Accidents.** 1.2 a day for 1000 people on groomed runs of their level. A level too hard adds 4 times this, or nearly 7 times when the run is harder than it
  says. Ice makes it x 1.7, a rough run or a ski route x 1.5, and the snowpark adds 2.4 for 1000 riders. A crowd multiplies both, up to x 3. Who gets hurt keeps 30 % of the opinion of the day.
- **The reputation** moves to the opinion of those who go home, by their number / 5000, and by 20 % of the way a day at most.
- **Balance.** Simulated, a ready-made resort has 55 000 to 145 000 visitors in most winters and far fewer in a bad one, a few hundred in the worst, 70 to 85 % of satisfaction, and queues up to 40 minutes in the
  holidays.

The panel of the day has the visitors and their satisfaction. The button `tool.visitors` opens a card with the figures of
the day, the main complaint and the longest queue. The panel of a selected lift or run has its skiers an hour, and the
queue of a lift. The report of the winter has the people, their satisfaction, their main complaint and the accidents.

Skiers move on the map (REQ-51): they queue, go up and ski down the open runs, 30 times faster than real ones. At most
160 parties are drawn, whatever the number of visitors, with one skier for each on the whole map and up to five from
close. They go as fast as the time: they stop with it, and at the fast speed they go 60 times faster, too fast for the
eye. Each one who skis down then becomes a smooth trail in the color of a jacket, that turns from one side of the run
to the other and fades behind (`Streaks`). Those on the lifts and the party followed are still drawn. They are hidden
when the days fly by, where only the figures are left, and at [night](#calendar-snow-and-opening). From about twice
closer than the whole map, a click on a skier follows the party: a yellow ring goes with it, and the card tells about
it (P-13). The package `crowd` only shows: it changes nothing in the rules.

Each one is drawn on skis or on a snowboard, on the runs, in the queues and on the chairs. A party in class is drawn as
an instructor in turquoise and yellow and five pupils behind, all on the same equipment.

The parties pay for the lifts, for the equipment they rent, for their lessons and in the shops ([Budget](#budget)). The pictures `images/visitors/*.png` are drawn by
`python3 -I scripts/generate-visitor-pictures.py`: change the script, not the files.

## Ski school

The school of the town teaches skiing and snowboarding to children and to adults (REQ-50, REQ-60, P-87). The rules are in the
package `school` (REQ-38) and their values in `season/visitors.json`, in `school`, `people.lessons` and `opinion.school`.

| Course | Runs it needs | Days | Badge of the children | Badge of the adults |
|---|---|---|---|---|
| First slides | Green | 3 | Mitten | Signpost |
| First turns | Green | 4 | Snowball | Cairn |
| Long turns | Blue | 5 | Sledge | Mountain hut |
| Fast turns | Red | 5 | Snowman | Pass |
| Steep runs | Black | 6 | Igloo | Summit |

- **Who learns.** Half of the parties of beginners, 12 % of the intermediate ones and 6 % of the advanced ones, only among those who stay.
  In a family the children learn, and their parents too in one family out of three. The lessons start on the day after
  they come, with the course of their level.
- **Places.** A ski school building has 250 pupils a day, in classes of 8. Those who are there for the longest are served first. The player
  only builds schools: the instructors belong to the school, not to the [staff](#staff).
- **Where they learn.** Each course needs open runs of its color, else a day counts for half. An open
  [moving carpet](#types-of-lifts) is enough for the two first courses, and a day there counts for one and a half. No class goes out
  when all is closed.
- **Badges.** At the end of a course the pupils earn its badge and start the next one if they stay. That day pleases them more. A party
  that learns together looks for harder runs after the second, fourth and fifth badges.
- **Balance.** Simulated, a school brings 10 000 to 100 000 Flakes more a winter.

The board of the school shows the badges given in the winter, those of the children and those of the adults, with how many were earned
on skis and on a snowboard. A badge nobody earned yet is pale. Under them are the pupils of the day among the places, the classes, the badges, and one
sentence on what would help the most: a school, more places, a missing run or a moving carpet. The card of a party that is followed has its last
badge on its picture, or the next one, pale, and how far it is.

`images/school/badges.png` is drawn by `python3 -I scripts/generate-school-pictures.py`: change the script, not the file. Each badge
is there with skis and with a snowboard. Their names and their pictures are those of the game: none is taken from a real school.

## Snowpark

The snowpark is a part of a run with rails, jumps and a halfpipe, for skiers and snowboarders (REQ-33, REQ-50, P-88). The rules are in the package
`snowpark` and their values in `season/snowpark.json`; what the riders think is in `riding` of `season/visitors.json`.

- **Placing it.** The button `tool.snowpark` asks for a click on a run. The park is 200 m long and 50 m wide, around this place or as near as
  the ends of the run allow, where the slope is from 8 to 38 %. Its own view opens at once. A violet sign marks it on the map, and a click on the sign opens the view
  again. There is one park in a resort. The button `tool.park_move` places it on another run, with all it has.
- **Its view.** The park is seen from above at an angle, as the [town](#town), from the arch at the top to the hut at the bottom. The
  player chooses a feature, sees it under the pointer, in red where it cannot be with the reason in the panel, and clicks. A click on a
  feature selects it. The keys, the zoom, the time and the budget are those of the town.
- **Room.** The ground is a grid of 40 by 10 cells of 5 m. Each feature keeps 2 free cells above it, to gain speed, and 2 below, to land.
- **Works.** What is planned is on a yellow ground. It is paid and built in the next night, in every season, and gives nothing back when
  it is removed. All can be undone before.

| Feature | Level | Cells | Price | Riders a day | Snow |
|---|---|---|---|---|---|
| Box | Green | 2 x 1 | 15 000 | 60 | 20 cm |
| Rainbow | Blue | 2 x 1 | 18 000 | 60 | 20 cm |
| Rail | Blue | 3 x 1 | 12 000 | 60 | 20 cm |
| Kinked rail | Red | 3 x 1 | 20 000 | 50 | 20 cm |
| Small jump | Green | 4 x 2 | 25 000 | 100 | 30 cm |
| Medium jump | Blue | 6 x 2 | 60 000 | 100 | 40 cm |
| Big jump | Red | 9 x 3 | 140 000 | 80 | 50 cm |
| Halfpipe | Red | 14 x 4 | 400 000 | 160 | 60 cm |

- **Opening.** The park opens with its run. Each feature needs its depth of snow there, that of the cannons included, and the jumps and the halfpipe
  close when the gusts pass 60 km/h. A closed feature has a no entry sign, and its card says why.
- **Who rides.** From 2 to 18 % of those on skis and from 15 to 60 % of those on a snowboard, by level. Each level likes the features of its color and
  those near it. A second feature of the same kind counts for 6 tenths of the first one, so a park with variety pleases more than a long row
  of boxes.
- **What it changes.** A good park gives the riders back up to half of what the day lacked, and draws up to 8 % more visitors. Too many riders for its places
  leave some of them disappointed. Riding brings more accidents. The shapers cost 0.2 % of the price of the open features each day.
- **Figures.** Each feature has an appeal: box, rainbow and rail 1, kinked rail 1.2, small jump 1.3, medium jump 1.7, big jump 2.2, halfpipe 3, x the
  taste of the level for its color. The park pleases by 1 - exp(-sum / 4). The share of each level who ride is, on skis then on a snowboard, 2 and 15 % of the
  beginners, 8 and 40 % of the intermediate ones, 14 and 55 % of the advanced ones, and 18 and 60 % of the experts. Simulated over six winters on six ready-made resorts, a park with everything costs 0.7 million Flakes, brings
  0.15 to 0.27 million more a winter with 3 to 5 % more visitors, and pays for itself in 3 to 5 winters. There are 12 to 22 % more accidents. Four small features for 70 000 Flakes pay for themselves in a winter or two.

The card at the right has the snow, what is open, the riders among the places, the cost of the shapers, how much those who learn and the good riders like
the park, and one sentence on what is missing; or the figures of the feature chosen or selected.

`ParkView` draws the park as `TownView` draws the town, with the camera, the light and the sheet of pictures of the package `isometric`, for all the zooms and
seven depths of snow. `ParkLife` moves up to 36 riders, on skis and on a snowboard, who choose features of their level, turn in the air, slide, go
from wall to wall in the halfpipe and fall sometimes. It changes no rule, and nothing of it is saved. The pictures `images/park/*.png` are drawn by
`python3 -I scripts/generate-park-pictures.py`: change the script, not the files. A new feature needs a line in `Feature`, in `snowpark.json`,
in `Profile` for the way of the riders and in `Command` for its button, its picture and its icon.

## Budget

`Budget` keeps the money of a resort, in Flakes (REQ-63), in the update step. The resorts of the player share one
`Treasury`: the cash, the loans and the accounts of the season. What one plans is set aside for the others too.
A resort costs a share of what its lifts, its runs, its snow cannons and its town cost to build (`resort` of
`budget.json`), by its [worth](#neighboring-resorts). The values are data, in the folder
`economy/` of the resources, which the editor checks: `lift-costs.json`, `cannon-costs.json`, and `budget.json` for the
rest (P-17 to P-19).

- **Plan.** Each lift, run, line of snow cannons, cross-country ski trail, blasting line, building and road has a price. What is planned is not paid yet, but its cost is set
  aside: what costs more than the money left cannot be planned, and the panel says so. Removing it or undoing it gives the
  cost back. A change that makes the plan cheaper is always allowed.
- **Works.** Each thing is paid when its [works](#works) are over, and the [snowpark](#snowpark) in the next night. What is built and then removed gives nothing.
- **Income.** Each day, each visitor pays the lifts, with a discount for small budgets. Those who rent pay 22 Flakes a day for
  skis or 26 for a snowboard, half of what is left of their budget at most, and the resort gets 35 % of it (`RentalRules`). A day of
  lessons costs 38 Flakes for a child and 45 for an adult, half of what is left at most, and the resort gets 25 % of it (`LessonRules`). All leave a part of the rest
  of the budget in the shops, less when the town lacks services. Those who stay pay a rent for their bed. The price of
  the lifts follows the kilometers of open runs, unless the player chooses it ([Automatic rules](#automatic-rules)), and
  nobody pays with all closed. The [cross-country ski trails](#cross-country-ski-trails) have a price of their own.
- **Costs.** Each day has the power of the open lifts, 160 Flakes for each kilometer of a usual night of the [groomers](#snow-groomers), the care of the trails and of the snowpark, in winter the pay of
  the [staff](#staff) and the [shuttles](#road-access), the water and the
  electricity of the snow cannons, the upkeep of all that is built, and the offices, in summer too. The repairs and the
  overhauls of the lifts come when they are needed ([Wear and breakdowns](#wear-and-breakdowns)), and so do the answers to
  the [events](#events).
- **Figures of the income.** With k kilometers of open runs, a day costs 15 + 50 x k / (k + 25) Flakes, and nobody pays more than half of the budget. The
  shops give the resort 17 % of what is left, x 0.4 to 1 with the share of the needs of the town that is covered.
- **Figures of the costs.**

  | Cost | Flakes |
  |---|---|
  | A run, a ski route, a cross-country ski trail | 150, 10 and 30 a meter |
  | Power of an open lift | 0.02 % of its price a day |
  | Grooming | For a run, 160 for each km of [work](#snow-groomers) of the night, so 80 to 264 a km with its [need](#calendar-snow-and-opening), and 30 % more on a steep one. 30 a km and a day for a trail |
  | Blasting line | 120 a meter, then 60 a charge |
  | [Snow groomer](#snow-groomers) | 350 000, with a place in a garage |
  | Snow cannons | 1 a cubic meter of water, 0.15 a kilowatt-hour |
  | Upkeep | 3 % a year of the price of all that is built, the town included |
  | Offices | 900 a day |

- **Money at the start.** 15 million on an empty mountain, 5 million with a whole resort, and in between in proportion to the share built.
- **Balance.** Simulated, a first resort of about 15 million earns 0 to 6 million a winter. In most winters a whole ready-made one earns 2 to 11 million, one half
  built 2 to 8, and one built to 20 % from -1 to +4. In a winter without snow they lose up to 7, 5 and 2.5 million.
- **Partners.** The former owners of a resort that merged take their share of the lifts, the shops and the rents each day.
- **Debt.** The money can go under 0. The resort goes on, but nothing more can be planned until it is over 0 again, and
  the bank does not wait for ever ([Bankruptcy](#bankruptcy)).

- **Loans.** The bank lends 1 million at a time, up to 5 million and 30 % of the price of what is built on the mountain, the town apart. Each day the
  resort pays 5 % a year of interest on what is left, and a part of the loan, so that it ends after 10 years. The player
  can pay back sooner. The money borrowed can be planned at once, and it is the way out of a debt. `LoanRules` holds the
  values, one for each thing a difficulty can scale (P-24).

The panel of the day has the money, with the cost of the works planned under it. While a lift, a run or snow cannons are
drawn, `PriceTag` shows their price and the money left beside the pointer, in red when there is not enough. The prices
shown are those of the difficulty of the game. The button `tool.budget` opens a card
with the price of the lifts, and the accounts of this season beside those of the season before: a season goes from the
end of a winter to the end of the next one. The result is what the money changed by, loans included. On a display too small for all
of them, the lines where nothing came or went are left out. While the card is
open, the buttons to borrow, to pay back and to choose the price of the lifts are under the panel. The report of the winter has what came, what went and the result.

## Bankruptcy

A resort that stays in debt too long is closed by the bank, and the game is lost (REQ-15). Without a debt the game never
ends. [Solvency](../game/src/main/java/com/b3dgs/snowcracy/economy/Solvency.java) follows the money of all the resorts of
the player together, each day (P-82).

- **The bank waits for a winter.** The day the money goes under 0, the time stops and the panel tells the last day: the
  end of the first winter that ends at least 120 days later (`patience` of `budget.json`), so that there is always a
  part of a winter left to earn money. This day stays under the money, in red, and the time stops again 30 days before.
- **The way out** is the one of the player: borrow, build less, choose the prices and the pay, or wait for a good winter.
  The game never borrows by itself. The bank forgets the debt after 30 days in a row without any, or on the last day.
  A resort that falls again before keeps the same last day.
- **The end.** On the day after the last one, a resort still in debt is bankrupt. The time never runs again, and nothing
  can be borrowed nor merged. The game goes back from the town to the map, the stamp booklet opens with a last stamp over it, and
  a button starts a new game, without asking twice. The saved game stays lost.
- **The slider** Patience of the bank goes from 0 to 300 %. At 0 the winter that goes on is the last chance.

On Relaxed and on Balanced, a whole resort left to itself has no debt in the first six winters. On Realistic some have
one from the second winter on, and the weakest are bankrupt in the sixth.

## Stamp booklet

The player has goals, as the stamps hikers collect in the huts of the mountain, and no end to reach (REQ-15, P-83).
[Goals](../game/src/main/java/com/b3dgs/snowcracy/goals/Goals.java) keeps the best value of each one, so nothing is ever
lost, and `ResortRecord` measures them each day in all the resorts of the player together.

| Goal | Measure | Levels | Then |
|---|---|---|---|
| Ski runs | Length of the runs built | 5, 20, 60 km | Twice more each time |
| Height difference | From the town to the highest lift, in the best resort | 300, 700, 1200 m | |
| Levels of runs | Different levels built | 2, 3, 4 | |
| Types of lifts | Different types built | 3, 6, 9 | |
| Visitors in a winter | All the visitors of a winter | 10 000, 50 000, 200 000 | Twice more each time |
| Visitors in a day | The visitors of a day of winter | 1000, 4000, 10 000 | Twice more each time |
| Happy visitors | Opinion at the end of a winter with 2000 visitors at least | 65, 75, 85 % | |
| Open days in a winter | Days with open runs, in the best resort | 100, 125, 140 | |
| Profit in a year | Result of the season without the works, the resorts bought and the loans | 1, 6, 20 million | Twice more each time |
| Beds in town | Beds of all the towns | 2500, 5000, 10 000 | Twice more each time |
| Resorts | Resorts of the player | 2, 3 | |
| Winters passed | Winters since the start | 1, 5, 10 | Twice more each time |

- The levels are data, `season/goals.json`: `targets`, then `growth`, by which the last level is multiplied again and
  again. With 0 the goal ends with its last level.
- The button `tool.stamps` is under the panel of the resort once it has a lift, since the column of the tools is full on
  a small screen. Its card takes the place of the budget. A stamp is pale until its first level, then blue, red
  and gold, and the dots beside it count the levels, so that the color is never the only sign.
- A new stamp is told in the panel for 14 days, with a yellow edge around the button. The time does not stop for it.
- What a resort has when the game starts is stamped without being told. So is what a game saved before the stamps has.

`images/stamps/*.png` are drawn by `python3 -I scripts/generate-stamp-pictures.py`: change the script, not the files. They
have only the ink, which the game colors.

## Road access

Those who come for the day take the road, and so do those who start or end their week. `RoadAccess` has the rules, once a day and without the
engine renderer: `Marshal` sends each car somewhere, and `RoadMap` finds the roads and the car parks on the ground. The values are in
`season/road.json` (P-78 to P-81).

- **The road.** It takes 550 cars in a morning without any queue, with 2.7 people in each. Coaches bring up to one day visitor in five,
  if the town has a bus station, and use much less of the road. More cars make a queue: 7 minutes and a half for each 10 % more.
- **Its state.** 6 mm of snow, as water, slow the cars: the road takes 65 % of them and costs 10 minutes. 18 mm, or a storm with
  snow, leave 35 % and cost half an hour. [Rocks on the road](#events) leave one half.
- **The queue.** From 20 minutes some people turn back, and nobody waits 100 minutes. The time lost changes the
  opinion of the day: 45 minutes halve the part of the way in it, with the complaint `reason.road`.
- **Figures of the road.** With more cars than it takes, the delay is that of its state + 75 minutes x (cars / cars it takes - 1), up to 240. The share
  that turns back goes from 0 at 20 minutes to all at 100. A coach has 45 seats and counts as 3 cars. Rocks cost 20 minutes too. A shuttle makes 4 trips of 50 seats, and its
  ride takes 15 minutes, more in the snow. The cars stop in the valley for up to 1.5 times what the shuttles can carry.
- **Car parks.** There are three places to park, at three heights:
  - **The town.** Its car parks and garages ([Town](#town)). A car park at more than 17 cells of the lifts needs a shuttle.
  - **The valley.** On the road before the town. When the road is full, cars stop there and a shuttle takes
    the people up: a shuttle uses the road as 3 cars and carries 50 people.
  - **The heights.** At the end of the road above the town. If a lift starts less than 500 m from it, people ski from there, also
    when the bottom of the resort has no snow: a second entrance of the ski area. All the others then go up by shuttle.
    Without such a lift, a shuttle brings its skiers down to the town.
- **Making them larger.** By 100 visitors at a time, up to 1500 in the valley for 400 Flakes each, and up to 400 on the
  heights for 1200 Flakes each. They are built day after day ([Works](#works)): the cost is set aside, and paid when they are
  finished. The days that are left are the same for all the places planned in a car park. What is built can be removed in the works season only, and gives nothing back.
- **Shuttles.** One carries 200 people in a morning and costs 700 Flakes a day. The game sends those that are needed, and the
  player can choose instead ([Automatic rules](#automatic-rules)). With too few of them people wait, up to an hour.
- **Balance.** Simulated over six winters on six ready-made resorts, the road costs 6 to 9 % of the money, more on a resort that earns nearly nothing, and 7 to 11 % of the
  visitors. A car park for 800 people in the valley brings back about two thirds of those who turned back, and pays for itself in
  1 to 6 winters. The slider of the road goes from nothing to three times the usual.

The panel under the title tells in winter when the road costs 15 minutes or more, how many people turned back or found no place, and when
the shuttles are too few. The report of the winter has those who could not come.

The button `tool.access` opens the card of the road: its state and the time lost, and a picture from the valley to the heights, under the
snow or not, with each car park, its altitude, its places and how full it is. The buttons to change the car parks and
the shuttles are under the panel, and the places where a car park can be have a sign on the map.

Cars, coaches, shuttles and snow ploughs drive on the map between 7:00 and 19:30, few at night, and queue under the town on a bad
morning. They come in the morning and leave in the evening, and go 3 times faster at most at the fast speed. A car park built is drawn with more or fewer cars, and
its sign has a gauge, from green to red. The package `traffic` only shows: it changes nothing in the rules. The vehicles are
hidden when the days fly by, as the skiers. The pictures `images/road/*.png` are drawn by
`python3 -I scripts/generate-road-pictures.py`: change the script, not the files.

## Town

The button `tool.town` (key T) shows the town in place of the mountain (REQ-30), from above at an angle, and
`tool.mountain` goes back. The days go on meanwhile, with the same panel, speeds, weather and light of the hour. The
rules are in `TownEditor`, in the update step, and their values in `town/town.json`, which the editor checks (P-40 to
P-42).

- **Ground.** 60 by 60 cells, made from the seed of the area: a road that crosses the valley, trees and rocks. An empty
  mountain has a village, with 1140 beds. A resort built at the start has a town that grows with the share built,
  up to 4140 beds. The slider of the building prices changes the prices here too.
- **Buildings.** 14 types, each with one service: chalets, flats and hotel (beds), car park, garage and bus station
  (places for the visitors of the day), restaurant (meals), food shop, gear rental, ski school, bar, ice rink and
  swimming pool (leisure), and the garage of the [snow groomers](#snow-groomers). A building stands on free ground beside a road, and trees are cut for it. The church and the
  station of the lifts are always there.

  | Building | Price | Gives | Cells | In the village | In a whole town | Days of works |
  |---|---|---|---|---|---|---|
  | Chalets | 300 000 | 40 beds, 8 Flakes a night each | 1 x 1 | 16 | 16 | 6 |
  | Flats | 2 400 000 | 500 beds, 5 Flakes | 3 x 2 | 1 | 6 | 13 |
  | Hotel | 2 200 000 | 250 beds, 14 Flakes | 2 x 2 | | 2 | 12 |
  | Restaurant | 350 000 | 300 meals | 1 x 1 | 2 | 8 | 7 |
  | Bar | 250 000 | 200 people having fun | 1 x 1 | 1 | 4 | 6 |
  | Food shop | 450 000 | 900 people | 2 x 1 | 1 | 4 | 8 |
  | Gear rental | 400 000 | 400 people | 1 x 1 | 1 | 5 | 6 |
  | Ski school | 300 000 | 250 pupils | 1 x 1 | 1 | 2 | 6 |
  | Car park | 400 000 | 300 day visitors | 2 x 2 | 2 | 3 | 5 |
  | Garage | 2 200 000 | 1200 day visitors | 2 x 2 | | 1 | 13 |
  | Bus station | 700 000 | 900 day visitors | 2 x 1 | | 1 | 8 |
  | Ice rink | 900 000 | 300 people | 2 x 2 | | 1 | 10 |
  | Swimming pool | 2 500 000 | 600 people | 2 x 2 | | | 14 |
  | Garage of the snow groomers | 600 000 | 3 machines | 2 x 1 | 1 | For the machines needed and one more | 8 |

  A cell of road costs 20 000. One visitor in two wants a meal at a time. Of those who stay, 80 % want a food shop and 35 % something to do, twice
  more on a wet day. Everybody who rents or learns needs a place.
- **Roads.** A click starts a road and each next click ends a part of it, with one corner. It must join another road.
  A road that something needs cannot be removed.
- **Works.** They follow those of the mountain ([Works](#works)): what is planned is seen through, then rises from the ground,
  its cost is set aside, and it is paid when it is finished. It can be removed or undone before. What is built can be removed in the works season
  only, and gives nothing back.
- **What it changes.** Nobody stays without a bed and nobody comes for the day without a place to park or a bus. The car
  parks away from the town have places too ([Road access](#road-access)). The
  rental shops give their equipment party by party ([Visitors](#visitors)), and so does the ski school with its places
  ([Ski school](#ski-school)). The other services are enough for a share of
  those who want them: this share changes the satisfaction, with the complaint
  `reason.services`, and a part of what the visitors leave in the shops. The beds pay a rent for each night, and all
  the buildings have an upkeep. Nothing has to be managed day after day (REQ-60).

The card at the right has the use of each service today and what is missing most, or the figures of the building chosen
or selected. It has one size. The button of the budget shows the accounts there and the one of the ski school its board; loans are asked on the mountain.
`TownPlanning` holds what the player does, `TownScreen` shows it.

`TownView` draws the town with the isometric layout of the engine. The ground is a tile map. The buildings and the trees
are cut into strips half a cell wide, drawn from the back to the front, since some buildings take several cells.
`TownSheet` makes their pictures again on a loading worker for each of the zooms and for seven depths of snow, from files
drawn at the closest zoom: they are never enlarged on a display up to 1080 lines high. At night the pictures `*-night.png`
add the lamps and the windows. The pictures `images/town/*.png` are drawn by
`python3 -I scripts/generate-town-pictures.py`: change the script, not the files.

**Life in the town.** `TownLife` moves the traffic and the people, and changes no rule: nothing of it is saved (P-44).

- People walk from a building to another one for a reason that has its hours (`Errand`): skiers go to the lifts in the
  morning and come back in the afternoon, a class follows its instructor, others shop, skate, dine or come home late.
  Some go from a rental shop to the lifts, and as many carry a snowboard as among the visitors of the day.
  `Wardrobe` dresses them for the weather: umbrellas under the rain, sledges on the snow, light clothes when it is warm.
- Cars and vans come in and leave by the road of the valley, a shuttle stops at the lifts, and a coach lets its passengers off
  at the bus station (`Garage`). A plough clears the snow, a horse pulls a sleigh; without snow there are bikes and a
  tractor. Vehicles stay on the right, wait behind each other and for those who cross (`Highway`).
- How many are seen follows the beds, the visitors, the weather and the hour (`Agenda`), up to 85 groups on foot and
  32 vehicles. A few stay at night. Beside the buildings people sit and stand, the ice rink has skaters from 9:30 to
  22:00, chimneys smoke when it is cold, and choughs fly over the roofs in the day.
- At night the vehicles have their lights, the streets their lamps, and the windows of the houses go dark one by one.
- All move at a pace the eye can follow: up to 2.8 times faster at the fast speed, 2 times when the days fly by, where the
  hours are too short and the same crowd is seen all day. They stop with the time.

`LifeStage` sorts them with the buildings from the back to the front, and `LifePainter` draws them from the same texture, so
that they cost little. Their pictures `images/life/*.png` are drawn by `python3 -I scripts/generate-town-life-pictures.py`.
The places where people rest and where smoke rises are in `Corner` and `Chimney`: a building whose picture changes needs
new ones.

The town painted at the bottom of the piste map follows the number of beds built, not the place of each building (P-43).
`TownPlanner` gives each house of an area the number of beds from which it is there, from the station of the lifts to the
outskirts. The houses that stand with 4140 beds are those of a whole resort, and blocks of flats come between and around
them up to about 12000 beds. The hamlets, the church, the station and the car park are always there.

## Piste map

[PisteMap](../game/src/main/java/com/b3dgs/snowcracy/map/PisteMap.java) goes from the settings of an area to its
picture, without the engine renderer: any thread can do it, and the same settings give the same area on every system.
Its `MapView` keeps the painted mountain of one size of picture, and paints any square part of it closer: after a change
of the plan or of the snow, only the last step below is done again.

1. `terrain`: a height field of 10 by 10 km from the `MapSettings` (seed, highest summit, steepest slope, flat ground,
   forest, difficulty of the lift access, exposure), cut by rivers, with a lake and the far ranges behind. The summits,
   ridges and lakes come from chance, or from the drawing of a [mountain made by hand](#mountains-made-by-hand).
2. `panorama`: the place of each point of the ground on the picture, and what hides what. `Panorama.cut` gives a part
   of the picture closer, where the ground follows smooth curves between the points of the height field.
3. `resort`: the lifts, then the runs, planned by chance or drawn by hand, and found on the real slopes: they go down, follow the shape of the mountain, may
   leave or meet other runs, and have the grade of their steepest 150 meters. Every station and every run is reached
   from the town and leads back to it. Then the town, its roads, the services and the names. The roads
   go to both ends of the valley and up to a hamlet on the heights, near the foot of a lift if there is one: a road is as gentle as
   the ground allows, from 10 to 15 %. A resort is planned with
   a view of 1920 by 1200, so that it is the same at every size of picture. An empty start has the town alone,
   and `Growth` cuts the resort for the shares between.
4. `painting`: the picture, without runs or text, once under the snow and once bare. `Painting` mixes the two for the
   `Look` of a day: its snow, and the beds of the town. The houses of the town are kept apart from the ground, as a
   list, so that a town that grows is drawn again without the mountain. `MapPainter` paints the whole picture or a part closer. Two parts that meet have the same pixels
   there: everything random follows from the place in the picture, never from the order of the painting.
5. `overlay`: runs, lifts, symbols, names and legend over the picture. They are placed on the whole map of a
   closeness (`Sketch`), then painted by parts, so that no name is cut. A name follows its run or its lift letter by
   letter. It looks for a free place, tries a smaller size, and is left out when there is none.

The player chooses all the settings of a [new game](#new-game). Known limits: 4 of 64 areas with all their
settings at an extreme have fewer than 5 lifts, 3 of them none, and a name may be left out on a crowded map.

## Sound and music

`Soundscape` plays all that is heard (P-70, P-71). It changes nothing in the game, and a sound that cannot be read leaves a warning in
the log. The interface sounds like the paper map it is, with paper, pencil, rubber and wood, and the resort like what is on a mountain: a
steel cable, ski edges, cowbells, the bell of the village, an alphorn. There is no electronic beep, and no sound for what the
pointer passes over or for the zoom.

- **Effects.** `Effect` has them. `ActionSounds` answers each command and each click with one: what is done, chosen, erased or
  refused. `DayWatch` tells what the days bring: a clank for a breakdown, a card for an event and a lower one for
  a trouble, the alphorn when the winter opens and ends. At the normal speed, the bell of the village rings when the lifts open, at noon and when
  they close. `EveningEffects` adds the rockets, the crackles and the cheers of a [torchlight evening](#torchlight-evenings), and
  `AvalancheEffects` the rumble of an [avalanche](#avalanches-on-the-map) and the dull crack of each charge of a [blasting line](#blasting-lines).
- **What is around.** `Ambience` has ten sounds that go on as long as they are true. `Around` says how loud each one is.

| Sound | When it is heard |
|---|---|
| Wind, gusts | Always a little, more with the gusts of the day, less close to the ground and in the streets. It howls from 45 km/h |
| Rain | When it rains in town |
| Birds, crickets | By day above 5 °C and by night above 11 °C, without snow on the ground or bad weather |
| Stream | Above 2 °C, louder when the map is seen closer |
| Lifts, skiers, snow cannons | As many as there are at work, louder when the map is seen closer, far away from the town |
| Streets | As many as there are visitors, in the town |

- They come and go in 1.5 seconds. While the player places something, only 35 % of them is left. While the time is stopped the lifts,
  the skiers, the streets and the snow cannons are silent, and the weather goes on.
- **Music.** `Jukebox` plays five pieces (`Tune`), chosen by `Mood`: winter, winter night, the seasons without skiers, and the town in both. The first one
  starts after 3 seconds. A piece always goes to its end, then only the mountain is heard for 45 seconds. The same piece never comes twice in
  a row.
- **Volumes.** The button Sound of the map and of the town (key M) opens two lines, one for the music and one for the sounds: a box to hear
  it or not, and two buttons that change it by 10 %, from 70 % and 80 % at the start. They are saved for the device in
  `sound.json`, apart from the resort, so a new game keeps them.
- `SoundBank` reads the effects and the ambiences one after the other on a worker, so they come in the first seconds. The music is
  read while it is played. `PausedDecoder` reads them in slices, since a web page has one thread.

The files are MP3, the one format every platform reads: `sounds/effects`, `sounds/ambience` and `sounds/music`, made by
`python3 -I scripts/generate-sounds.py` without any recording: change the script, not the files. `--check` measures them: length, loudness,
silence at the ends and joint of the loops. To add a sound, add a constant to `Effect`, `Ambience` or `Tune`, and to the script a file
named as the constant, in lower case with hyphens.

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
the size of the surface when it is entered. The options give the saves their name and
their largest size, with `withStorage`.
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
| `com.b3dgs.snowcracy.scene` | The scenes: their state and the frame they draw. `MapScene`, `TownScreen`, `ParkScreen`, `SetupScreen` | `construction`, `evening`, `eveningview`, `fleet`, `fleetview`, `avalancheview`, `snowpark`, `parkview`, `parklife`, `isometric`, `audio`, `atmosphere`, `daylight`, `hud`, `guide`, `setup`, `difficulty`, `planning`, `town`, `townview`, `crowd`, `traffic`, `road`, `visitors`, `season`, `staff`, `viewer`, `map`, `overlay`, `painting`, `link`, `resort`, `save`, `strings`, `terrain`, `numeric`, the engine |
| `com.b3dgs.snowcracy.hud` | The buttons, the panel, the cards of a lift, of snow cannons, of the visitors, of the budget, of the staff, of the road, of the stamps, of the ski school and of what happens, the day over the map, those of the town and of the snowpark, and the panel of a new game: `Hud`, `TownHud`, `ParkHud`, `SeasonPanel`, `PriceTag`, `DataCard`, `VisitorCard`, `PageCards`, `BudgetCard`, `StaffCard`, `RoadCard`, `StampCard`, `SchoolCard`, `Postcard`, `FigureCard`, `SoundPage`, `SetupPanel`, `GuideNote`, `Tooltip`, `ToolStack`, `InfoPanel`, `Signposts`, `Fold` | `construction`, `avalanche`, `evening`, `fleet`, `snowpark`, `nordic`, `audio`, `guide`, `setup`, `difficulty`, `planning`, `town`, `season`, `goals`, `road`, `traffic`, `events`, `visitors`, `school`, `crowd`, `economy`, `snowmaking`, `operation`, `maintenance`, `staff`, `weather`, `calendar`, `map`, `terrain`, `overlay`, `painting`, `link`, `resort`, `numeric`, the engine |
| `com.b3dgs.snowcracy.guide` | What a new player should do next, and its marks on the map: `Guide`, `Advice`, `LiftIdea`, `GuideMarks` | `planning`, `season`, `resort`, `viewer`, `map`, `overlay`, `save`, `numeric`, the engine |
| `com.b3dgs.snowcracy.audio` | What is heard: `Soundscape`, `Effect`, `Ambience`, `Tune`, `Volumes` | `townlife`, `season`, `events`, `calendar`, `weather`, `save`, `numeric`, the engine |
| `com.b3dgs.snowcracy.setup` | The settings the player chooses for a new game: `NewGame`, `Setting`, `Section` | `difficulty`, `map`, `terrain`, `numeric` |
| `com.b3dgs.snowcracy.planning` | What the player does on the map, and its marks: `Planning`, `PlanningMarks`, `MapGauges`, `ParkTool`, `BlastTool` | `construction`, `snowpark`, `nordic`, `season`, `viewer`, `map`, `overlay`, `operation`, `visitors`, `maintenance`, `weather`, `resort`, `numeric`, the engine |
| `com.b3dgs.snowcracy.townlife` | Who goes through the streets of the town, why and when: `TownLife`, `Moment`, `Errand` | `season`, `town`, `calendar`, `weather`, `numeric`, the engine |
| `com.b3dgs.snowcracy.townview` | The picture of the town and how close it is seen: `TownView`, `TownCamera`, `TownSheet`, `LifePainter` | `construction`, `isometric`, `town`, `townlife`, `viewer`, `daylight`, `numeric`, the engine |
| `com.b3dgs.snowcracy.isometric` | What the views from above at an angle share: `IsometricCamera`, `IsometricLight`, `Atlas`, `Bitmap` | `viewer`, `daylight`, `numeric`, the engine |
| `com.b3dgs.snowcracy.snowpark` | The snowpark, its features, what opens and what the player does there: `ParkEditor`, `ParkPlanning`, `ParkDay`, `ParkRules`, `Feature` | `difficulty`, `resort`, `terrain`, `save`, `numeric`, the engine |
| `com.b3dgs.snowcracy.nordic` | The cross-country ski trails of a day, and what they follow: `NordicDay`, `NordicRules` | `difficulty`, `operation`, the engine |
| `com.b3dgs.snowcracy.parklife` | Those who ride in the snowpark: `ParkLife`, `Rider`, `Trick`, `Profile` | `snowpark`, `visitors`, `townlife`, `resort`, `numeric`, the engine |
| `com.b3dgs.snowcracy.parkview` | The picture of the snowpark: `ParkView`, `ParkCamera`, `ParkSheet`, `RiderPainter` | `snowpark`, `parklife`, `isometric`, `town`, `viewer`, `daylight`, `numeric`, the engine |
| `com.b3dgs.snowcracy.evening` | The torchlight descent and the fireworks of the holidays, when they are held and their way: `Evening`, `Descent`, `EveningRules` | `difficulty`, `visitors`, `calendar`, `resort`, the engine |
| `com.b3dgs.snowcracy.eveningview` | The torches and the fireworks on the display: `EveningEffects`, `TorchLine`, `Fireworks` | `evening`, `season`, `visitors`, `audio`, `crowd`, `viewer`, `map`, `resort`, `numeric`, the engine |
| `com.b3dgs.snowcracy.fleet` | The snow groomers the player owns, what they do in a night and cost: `Fleet`, `FleetRules` | `difficulty`, `save`, the engine |
| `com.b3dgs.snowcracy.fleetview` | The snow groomers at night on the map, which change no rule: `GroomerEffects`, `WayMap`, `Round` | `season`, `operation`, `calendar`, `crowd`, `viewer`, `map`, `resort`, `numeric`, the engine |
| `com.b3dgs.snowcracy.avalancheview` | The avalanches on the map, and the blasting lines at work, which change no rule: `AvalancheEffects`, `SlideFinder`, `Slide`, `BlastEffects` | `avalanche`, `season`, `weather`, `calendar`, `audio`, `crowd`, `viewer`, `map`, `overlay`, `resort`, `terrain`, `numeric`, the engine |
| `com.b3dgs.snowcracy.crowd` | The skiers who move on the map: `Crowd`, `CrowdPainter`, `Gliders` | `season`, `nordic`, `visitors`, `school`, `viewer`, `map`, `overlay`, `resort`, `numeric`, the engine |
| `com.b3dgs.snowcracy.season` | The days of a resort, and what they change: `Season`, `SeasonRules`. What the resorts of the player share, the time, the weather and the snow, is in `Country`, and what the days change in one of them in `ResortDays` | `construction`, `avalanche`, `evening`, `fleet`, `snowpark`, `nordic`, `goals`, `events`, `difficulty`, `town`, `economy`, `visitors`, `calendar`, `weather`, `operation`, `maintenance`, `staff`, `road`, `snowmaking`, `link`, `resort`, `terrain`, `save`, `numeric`, the engine |
| `com.b3dgs.snowcracy.road` | How the visitors reach the resort, its car parks away from the town and its shuttles: `RoadAccess`, `RoadMap`, `Marshal`, `RoadRules` | `construction`, `difficulty`, `weather`, `resort`, `terrain`, `save`, `numeric`, the engine |
| `com.b3dgs.snowcracy.traffic` | The vehicles and the car parks on the map: `RoadTraffic`, `TrafficPainter`, `ParkSign` | `construction`, `road`, `season`, `town`, `crowd`, `calendar`, `viewer`, `map`, `numeric`, the engine |
| `com.b3dgs.snowcracy.events` | What happens by chance, and the answers of the player: `Events`, `EventType`, `EventRules` | `difficulty`, `save`, `numeric`, the engine |
| `com.b3dgs.snowcracy.visitors` | Who comes, where they ski and what they think: `Visitors`, `Traffic`, `DayCrowding`, `DayJudge`, `VisitorRules` | `snowpark`, `school`, `difficulty`, `town`, `operation`, `weather`, `calendar`, `resort`, `terrain`, `save`, `numeric`, the engine |
| `com.b3dgs.snowcracy.school` | What the ski school teaches, and its badges: `Course`, `Lessons`, `SchoolDay`, `BadgeBook`, `SchoolRules` | `resort`, `save`, the engine |
| `com.b3dgs.snowcracy.town` | The town, its buildings, roads and services, and what the player does there: `TownEditor`, `TownPlanning`, `TownRules`, `Amenities` | `construction`, `difficulty`, `save`, `numeric`, the engine |
| `com.b3dgs.snowcracy.operation` | What is built, what is open and what the player asks: `Works`, `Operation`, `Orders`, `OperationRules`, `WorkRules` | `construction`, `avalanche`, `maintenance`, `staff`, `snowmaking`, `weather`, `resort`, `terrain`, `save`, `numeric`, the engine |
| `com.b3dgs.snowcracy.construction` | How far the works are, day after day, and their bar: `Schedule`, `Progress`, `WorkBar` | The engine |
| `com.b3dgs.snowcracy.maintenance` | How the lifts wear, break down and are repaired: `Maintenance`, `MaintenanceRules` | `difficulty`, `resort`, `save`, the engine |
| `com.b3dgs.snowcracy.staff` | Who works in the resort in winter, how many can be hired and their pay, and how each one lives the winter: `Staff`, `Worker`, `Labor`, `StaffRules` | `difficulty`, `calendar`, `resort`, `save`, `numeric`, the engine |
| `com.b3dgs.snowcracy.snowmaking` | The snow cannons at work and their snow: `Snowmaking`, `SnowmakingRules` | `weather`, `calendar`, `resort`, `terrain`, `save`, `numeric`, the engine |
| `com.b3dgs.snowcracy.economy` | What things cost, and the money of the resorts: `Prices`, `Budget`, `Treasury`, `Loan`, `Solvency`, `BudgetRules` | `difficulty`, `visitors`, `school`, `operation`, `maintenance`, `calendar`, `resort`, `terrain`, `save`, `numeric`, the engine |
| `com.b3dgs.snowcracy.avalanche` | The danger of avalanches of each day: `Avalanches`, `DangerLevel`, `AvalancheRules` | `weather`, `terrain`, `save`, `numeric`, the engine |
| `com.b3dgs.snowcracy.weather` | The weather and the snow: `WeatherSource`, `Snowpack`, `Climate` | `difficulty`, `calendar`, `terrain`, `save`, `numeric`, the engine |
| `com.b3dgs.snowcracy.difficulty` | How heavily each thing weighs on the game: `Difficulty`, `Weight`, `Preset` | `save` |
| `com.b3dgs.snowcracy.goals` | What the player aims for, and the levels reached: `Goal`, `Goals`, `GoalRules` | `save`, the engine |
| `com.b3dgs.snowcracy.calendar` | The dates, the seasons, the holidays, the hours and the speeds: `GameDate`, `Calendar`, `DayHours`, `Pace` | `numeric`, the engine |
| `com.b3dgs.snowcracy.atmosphere` | The weather over the map: `WeatherEffects`, `Air` | `daylight`, `viewer`, `map`, `weather`, `numeric`, the engine |
| `com.b3dgs.snowcracy.daylight` | The sun, the moon and the light of the hour over the map: `DayEffects`, `Heavens`, `Light` | `calendar`, `viewer`, `map`, `terrain`, `numeric`, the engine |
| `com.b3dgs.snowcracy.viewer` | The map on the display: how close it is seen, and its tiles: `MapViewer`, `MapCamera`, `MapFinder` | `map`, `overlay`, `painting`, `resort`, `terrain`, `numeric`, the engine |
| `com.b3dgs.snowcracy.map` | An area, from its settings to its picture, and its neighbors: `PisteMap`, `MapView`, `Neighbor` | The packages below but `strings` |
| `com.b3dgs.snowcracy.overlay` | Runs, lifts, snow cannons, cross-country ski trails, blasting lines, names, symbols and legend over the picture: `MapOverlay`, and the outline fonts | `resort`, `panorama`, `terrain`, `numeric` |
| `com.b3dgs.snowcracy.painting` | The picture of the mountain, the forest and the town: `MapPainter`, and the small one of a mountain to choose: `Miniature` | `resort`, `panorama`, `terrain`, `numeric` |
| `com.b3dgs.snowcracy.resort` | The lifts, runs, snow cannons, cross-country ski trails, blasting lines, town, services and names of an area, generated or placed by the player: `ResortPlanner`, `ResortEditor`, `Resort`, `Access` | `panorama`, `terrain`, `save`, `numeric` |
| `com.b3dgs.snowcracy.link` | Where a cable can link two resorts: `LinkFinder`, `LinkPlan`, `Border` | `resort`, `terrain`, `save`, `numeric` |
| `com.b3dgs.snowcracy.panorama` | The view of the area from the front: `Panorama` | `terrain`, `numeric` |
| `com.b3dgs.snowcracy.terrain` | The ground of an area, random or made by hand: `MapSettings`, `Area`, `Terrain` | `save`, `numeric` |
| `com.b3dgs.snowcracy.numeric` | Grids, noise and functions with the same result on every system, and `Pause`, which cuts a long computation into slices | The engine |
| `com.b3dgs.snowcracy.save` | The named values of a saved game: `StateWriter`, `StateReader`. Each package that keeps a state calls it | The engine |
| `com.b3dgs.snowcracy.strings` | The texts the player sees: `Strings` | The engine |

Add a package for each new subject (for example `world`) with its row here; no package calls the root
one. The resources are in the folder of the root package (`Game.RESOURCES`), the strings files in
its folder `strings/`, what the days follow in `season/`, and the values of the town in `town/`.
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
these characters. `FontsTest` checks that each font has them all. The names of the summits, runs, lifts,
towns and visitors are texts too: a file may give any names in its language, not translations. The names in French, Spanish, German,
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
- The level format, and the playtest hook on a level instead of the initial
  scene.
