# Snowcracy: what the game is

A realistic 2D ski resort management game, played on a paper-style piste map. This page says what the game must be.
[game.md](game.md) says how the current build works.

Each statement has one of three states, so that a suggestion is never taken for a decision:

| State | Identifier | Meaning |
|---|---|---|
| Decided | `REQ-` | The owner asked for it. Follow it |
| Proposed | `P-` | A suggestion the owner has not confirmed. Build it so that it is easy to change |
| Open | `Q-` | Nobody has decided. Do not choose silently: the recommendation is only a suggestion |

When the owner settles a proposal or a question, it becomes a requirement here in the same pull request, and its old
line goes.

## The game in short

The player runs a ski resort: draws lifts and slopes on the piste map, develops the town, and lives with the snow, the
calendar, the money and the skiers. The constraints are those of the real world: weather, snow cover, road access,
holidays and attendance, what is open or closed, available workers, the layout and level of the slopes, the lifts.

## Decided

### First playable version

- **REQ-02 One winter.** One random map, where the player places lifts and slopes, then one winter with snow, visitors
  and a simple budget. The works are done before the winter starts (REQ-25). The town (REQ-30) is not part of it.

### Starting a game

- **REQ-10 Sandbox.** The game is a sandbox. There are no hand-written scenarios for now; they may come later.
- **REQ-11 Choice of the start.** The player chooses how developed the resort is at the start: nothing at all, or a
  resort already developed to a chosen percentage.
- **REQ-12 Choice of the ski area.** The player starts on a carefully made ski area delivered with the game, or on a
  random one, which may be less perfect and more repetitive.
- **REQ-13 Random area settings.** A random area is fully customizable: maximum height, maximum slope in percent,
  probability of flat ground, trees, difficulty of access for the lifts, exposure (north, south, east, west).
- **REQ-14 Difficulty sliders.** Many sliders set how heavily each thing weighs on the game: weather, money, loans and
  repairs, random events and so on.
- **REQ-15 Bankrupt, or without an end.** The player loses when the resort is bankrupt. Without that, the game can go on
  for ever, with milestones to aim for.

### The piste map

- **REQ-20 Main view.** The piste map, in the style of a printed ski resort plan, is the main view of the game. The
  player works on it: it is not only a picture.
- **REQ-21 Building on the map.** On this map the player chooses where the lifts and the slopes go, and sets the level
  of each slope.
- **REQ-22 Look.** The look is that of the approved map prototype: its snow, peaks, rock, trees, distant mountains,
  town, and slope shapes and colors.
- **REQ-23 Made by the game.** The game generates its maps itself, in Java. No external tool and no ready-made picture.
- **REQ-24 Consistent slopes.** Slopes follow the shape of the mountain, and can merge and split on the way.
- **REQ-25 Works in summer.** The player can plan lifts and slopes at any time of the year. The works are done in
  summer.
- **REQ-26 Slope level.** The game suggests a level from the steepness of the slope, and the player can change it. A
  level that does not fit costs satisfaction and safety.
- **REQ-27 Snow on the map.** The map shows the amount of snow, which changes with the weather. The snow cover is part
  of the rendering, never a fixed picture.
- **REQ-28 Types of lifts.** The player can place every type of lift since the beginning: moving carpet
  in a clear plastic tunnel, mainly for the beginners, rope tow, detachable platter
  lift, T-bar for two, chairlifts with 2 seats in wood, 3 and 4 seats, detachable chairlifts with 4 and 6 seats, egg
  gondola with about 6 places, modern gondola with 12, and cable car with two cabins that go opposite ways. While a lift
  is drawn, the game shows a nice picture of it with all its data: length, height difference, cost. This box has one
  size, with room for the longest texts, length and cost. The speeds and the times to the top are those of real lifts.
  The longest section between two stations is about 2000 m for a ski lift, 1500 m for fixed chairs with 4 seats, 2500 m
  and 3000 m for detachable ones with 4 and 6 seats, 2000 m for an egg gondola and 5000 m for a modern one.
  The rope tow is the shortest type, because it is uncomfortable and not for a technical reason.
- **REQ-29 Lines of the lifts.** A ski lift can turn by 30° to 90°. A chairlift can have an old-style mid station.
  A mid station starts a new section, so that a lift covers more. Both are drawn with the lift, not as a mode apart: a
  click elsewhere goes on, with a pillar for the angle if it is allowed, and a second click on the same place
  plans the lift. A point placed stays there and is the start of the next part, for a lift as for a run.

- **REQ-31 Zoom of the map.** The player zooms into the map as into an online map. It is painted again at each level, with
  more detail when closer: it is never an enlarged picture. It feels immediate.

### The town

- **REQ-30 Town view.** A special view develops the resort town: buildings, accommodation, food, parking, bus link and
  so on.

- **REQ-32 Road access.** Heavy snow and the crowds of the holidays slow the arrivals. There are car parks at different places and
  heights, shuttles, also for the far car parks, and the traffic is seen.
- **REQ-33 Snowpark.** A run has a snowpark, for skiers and snowboarders. It has a view of its own, from above at an angle, where the player
  places rails, jumps and a halfpipe.
- **REQ-34 Ski routes.** As in the Swiss Alps, the map has ski routes in yellow and black: ways down that are marked, neither
  maintained nor patrolled, for experienced skiers and snowboarders.
- **REQ-35 Cross-country ski trails.** The map has cross-country ski trails, drawn in green. Some of the ready-made resorts have ski routes and
  cross-country ski trails, not all.
- **REQ-36 Blasting lines.** Light cable lines with few pylons drop small charges over the slopes, to set off the avalanches when the risk is
  too high.
- **REQ-39 Life in the town.** Cars, buses, people and all kinds of activities bring the town to life, by day and by night.

### Time and seasons

- **REQ-40 Calendar.** The calendar is like the real one: 365 days a year, with snowfalls, periods without snow and so
  without skiing, storms, changing snow quality, and school holidays.
- **REQ-41 Active phase.** Time runs continuously when there is something to do: there is snow, there are workers, and
  the resort can be managed (lifts, slopes, buildings). For lifts and slopes, this means planning them (REQ-25).
- **REQ-42 Quiet phase.** When there is nothing to do, with no snow and nothing special to plan, the player lets the days
  fly by at a very high speed. The time never goes faster by itself and never skips the night. The summer works (REQ-25)
  go on during this phase, and the player can still stop to develop the town.
- **REQ-43 Speed set by testing.** The length of a game year is found by playing and adjusted to what is fun. The
  speeds are data, never values spread in the code.
- **REQ-44 Two kinds of players.** The game is fun with 10 to 15 minutes to play, and does not become too repetitive
  over hours.
- **REQ-45 Pause and speeds.** The player can pause and choose between four speeds, in one list: normal, a day in 24
  minutes; fast, a day in 24 seconds; super fast, a week in a second; ultra fast, a month in a second. The skiers move
  in proportion to the speed.
- **REQ-48 Stop on a major event.** The time stops by itself when something major happens.
- **REQ-56 No skiing at night.** Nobody skis or waits at a lift at night. Night skiing comes later.
- **REQ-49 Clocks.** The player sees the hour at the resort, and the real time of the system.

- **REQ-46 Weather on the map.** The map shows the weather of the day: the snow and the rain that fall, the wind and the
  fog.
- **REQ-47 Sun and moon on the map.** The sky of the map shows the sun and the moon, and the colors of the map shift with
  them. They move slowly at the normal speed and fast at the fast ones. The sun goes from east to west as in reality, seen
  from the direction the resort looks at.
- **REQ-52 Conditions of the day.** The snow report shows all the conditions of the day, the quality of the snow, the
  temperature, the wind, the clouds and the fog, and how many skiers are on the mountain, each with a ski pass.
- **REQ-53 Snow by the hour.** The quality of the snow changes through the day with the side of the slope: in full sun
  the south suffers after 13:00, while the north keeps a better snow, but harder in the morning, even icy.
- **REQ-54 Torchlight evenings.** On a given day of the school holidays, for example each Friday, there is a torchlight descent,
  beautiful to look at, and fireworks after it.
- **REQ-55 Danger of avalanches.** The risk level of the day is shown close to the weather, as on the international scale.
- **REQ-57 Avalanches on the map.** The player sees avalanches come down the mountain, as an effect.
- **REQ-58 Crowding.** The map shows over each run how dense its skiers are, over each lift how full it is, and how crowded the snowpark is.
  Too many skiers raise the risk of accidents.
- **REQ-59 Snow and grooming of each run.** The map shows the quality of the snow of each run and how much it needs the groomers. The
  need rises a lot with the snowfall, the rain, the sun and the heat.

### Skiers

- **REQ-50 Live information.** The player sees live information on the skiers: satisfaction, money, ski level, rented
  or own equipment, family size.
- **REQ-51 Detail by speed.** At high speed the player sees totals and averages. At low speed or in pause, the player
  can follow individual skiers.
- **REQ-37 Skis and snowboards.** Wherever this page says to ski, it is on skis or on a snowboard, both. Visitors have their own equipment or rent it.
- **REQ-38 Ski school.** A school teaches by level, with a nice badge for each level, to children and to adults. Its names and badges are those of the
  game (REQ-72).

### Management

- **REQ-60 No micromanagement.** Work follows rules by default. For example, slope maintenance is automatic: the player
  never has to send a worker.
- **REQ-61 Manual control on request.** The player can untick each automation later, to control it by hand.
- **REQ-87 Closing by hand.** The player can close any lift or run. By itself, the game closes a run that is too dangerous for
  the skiers of its level.
- **REQ-62 Growing beyond the resort.** Depending on the map, the resort grows by linking to another existing resort,
  bought or merged, or into a free area. A resort that joins is run like the player's own: lifts and runs are built there too, with one budget for all.
- **REQ-73 Snow groomers.** The resort owns snow groomers, kept in garages built in the town, 3 machines at most in each. A machine grooms 10 km of
  slopes in a usual night and about 6 km after a big snowfall, less on steep slopes. The machines needed are the kilometers of slopes divided by 10, rounded up. Each one has 2
  drivers, one for each half of the night ([Snow groomers](game.md#snow-groomers)).
- **REQ-74 Groomers at work on the map.** At night the map shows the groomers moving on the runs, as many as the player bought to cover the needs.
- **REQ-65 The map unfolds.** The piste map unfolds on the neighboring resorts, with a nice fit: the two sides of a pass
  in one continuous landscape, or a far valley linked by a cable car.
- **REQ-66 The opposite valley.** The player can cross the range to the resort of the adjacent valley: the map then shows
  the other side, with the opposite exposure (from north to south, for example).
- **REQ-63 Game currency.** Money is a fictional currency of the game, never a real one. It is called Flakes,
  and its symbol is a gold snowflake.
- **REQ-64 Snow cannons.** The player can place snow cannons, in several models.
- **REQ-88 Snow cannons matter a lot.** A resort without snow cannons has about half of its runs open on average, against 78 % with them. It is
  a constraint of the real world, kept on purpose: the balance of the game does not make up for it.
- **REQ-67 Staff.** The resort hires for the winter. Fewer workers are available in some winters, and too few close lifts or reduce the grooming. Each
  worker has a form of the moment, exceptional days off, sick or for any reason, a skill for the task, a salary, and a mood. It is automatic by default.
- **REQ-68 Wear of the lifts.** Each lift shows the life it has left before its expected overhaul. It can also break down by chance, for a short or a long
  repair.
- **REQ-69 Events.** Random events happen, beyond the breakdowns of the lifts.

### Interface

- **REQ-80 Ergonomics.** The game is as easy to use as possible: it follows the natural reading of the eyes and natural
  actions, from known good practices and from tests.
- **REQ-81 An interface of its own.** The interface is not the one of the large games, made many times before. What the
  players expect everywhere and is considered mandatory can be the same.
- **REQ-82 Buttons.** Each button has a simple icon that represents it best. It lights up under the
  pointer. One button ends the game.
- **REQ-83 Read without color.** Each level of a run has a sign as well as a color, on the map, in the legend and on its
  button.
- **REQ-84 Price at the pointer.** While the player draws, the price and the money left are beside the pointer.
- **REQ-85 Sound and music.** The game has sounds and music.
- **REQ-86 First minutes.** A light guide on the map helps a new player.

### Texts and technology

- **REQ-70 Translatable.** Every text can be translated, the names written on the map included. No language is written
  in the code.
- **REQ-72 No trademark.** The game holds no trademark and no direct reference to a real resort, brand or product. Real
  references can be kept for the work, outside what is packaged with the game.
- **REQ-71 Engine.** The game is written in Java with LionEngine v11.

## Proposed

- **P-01 Days that fly by** for REQ-43 and REQ-45: at the super fast and the ultra fast speeds the hours are not lived. The clock has no
  hour, the light is the one of the middle of the day, so that the map does not blink, and the skiers and the vehicles are
  hidden. At a slower speed the hours start again at 9:00. The time runs at the normal speed while the player places something.
- **P-02 List of sliders** for REQ-14. The first ones are in the game ([New game](game.md#new-game)), the others wait
  for the rule they would weigh on:

  | Group | In the game | Waiting for a rule |
  |---|---|---|
  | Weather | Snowfall, warm and cold spells, dry spells, storms, how much winters differ | |
  | Money | Money at the start, building prices, running costs, spending of the visitors, loan interest, patience of the bank | |
  | Lifts | Wear, breakdowns, prices of the repairs and overhauls, how often few workers can be hired | |
  | People | Number of visitors, how hard they are to please, how much the lift price matters, accidents | |
  | Random events | How often they happen, how long the troubles last and cost | |

- **P-03 Presets.** Three presets, Relaxed, Balanced and Realistic, set all the sliders at once. Each slider can still
  be changed afterwards. Their values are a first try, to adjust after playing: Balanced is the usual game, and on
  Realistic a whole resort left to itself makes much less money ([New game](game.md#new-game)).

- **P-04 First calendar** for REQ-40: an invented northern one, in a data file. The game starts on 15 November, the
  winter season goes from 1 December to 25 April, and the works take the rest of the year. School holidays: Christmas,
  winter, spring and summer.
- **P-05 Works.** Everything planned takes 1 to 14 days, all at the same time, and is paid when finished. The works start in the works season
  only and those started go on in winter. What is built is removed only in the works season. The map and the town show
  how far each one is ([Works](game.md#works)). The time stops at the start and at the end of the winter.
- **P-06 Automatic opening** for REQ-60: a run opens with 20 cm of snow, a drag lift with 10 cm, and each type of lift
  stops in its own wind, from 55 to 100 km/h. Simulated, runs are open on 100 to 142 of the 146 days of most winters, and on 1 to 78 in a bad one, about one in four.
- **P-07 Forecast.** The player knows the weather of the three next days, and it is always right.
- **P-08 Figures of the lifts** for REQ-28: the slopes and the capacities of
  [the game](game.md#types-of-lifts), and the longest section of the types REQ-28 does not give, are orders of magnitude
  of real lifts. A lift has one mid station at most, cabins can have one as chairs, and the game
  suggests a type as it suggests the level of a slope. All the types are available from the start.
- **P-09 First costs of the lifts** for REQ-28: one Flake is about one euro, and the prices
  are orders of magnitude of real lifts, from about 30 000 for a rope tow and 300 000 for a moving carpet of 200 m to about 24 million for a cable car of 3 km ([the prices](game.md#types-of-lifts)).
- **P-10 Snow cannons** for REQ-64: five models, from an old air-water gun to a snow factory that works in any weather,
  placed in lines beside a run. By default they work by themselves from 1 November to 20 March, until the run has 50 cm
  of snow. The player can also run them at full power, up to 120 cm, or stop them.
  [The figures](game.md#snow-cannons) are orders of magnitude of real machines. Simulated, they bring the worst winter from 1 to 69 % of the runs open and
  a usual one from about 50 to 78 %, and pay for themselves in 3 to 12 winters: they insure against bad winters, and earn in usual ones too. REQ-88 keeps this weight.
- **P-11 First costs of the snow cannons**: orders of magnitude of real ones, from about
  6 000 Flakes for an old gun to 650 000 for a snow factory, with 250 to 300 for each meter of run with pipes.
- **P-12 First market** for REQ-50: at most about 3 000 people think of coming for a day and
  6 000 of staying, within the beds of the town (P-42). A developed resort gets 55 000 to 145 000 people in most winters. The reputation starts at
  50 % and follows the satisfaction of those who go home.
- **P-13 Skiers on the map** for REQ-51: at most 160 parties are drawn, 30 times faster than real ones at the normal
  speed and 60 times faster still at the fast one, where those who ski down become smooth colored trails. They are
  hidden when the days fly by, and the player follows one with a click, only from close enough.
- **P-14 Satisfaction** for REQ-26 and REQ-50: the price weighs 0.25, the level of the runs and the queues 0.22 each, the weather 0.16, the services of the
  town and the way to come 0.15 each, the variety 0.13 and the snow 0.12. The marks are multiplied and not added, so that one very bad thing is enough to spoil a day
  ([Visitors](game.md#visitors)). There are about 1.2 accidents for 1 000 skiers a day on runs of their level, more on harder ones and on ice.
- **P-15 Budget of the visitors** for REQ-50: about 60 to 260 Flakes a day for each person. Half of it at most goes in the lift
  pass, and the resort gets 17 % of the rest from its shops, or less when the town lacks services.
- **P-16 How the weather is shown** for REQ-46: it is only seen, and changes no rule beyond those of the weather itself.
  Fog has no rule of its own: it fills the valley on calm cold days, and clouds hide the summits on bad ones. The weather
  goes on while the time is stopped, and fades while the player places something.

- **P-17 Budget** for REQ-02: 15 million Flakes at the start on an empty mountain, 5 million with a whole resort,
  and between the two for a resort partly built.
  What is planned is set aside, then paid when it is built, and the plan never costs more than the money there is.
  Something removed gives nothing back. In debt the resort goes on, but nothing more can be planned, and the bank
  waits for a winter only (P-82).
- **P-18 Price of the lifts** for REQ-60: the game sets it, from 15 to 65 Flakes a day, higher with more open runs, as
  long as the player does not choose it (P-23).
- **P-19 First running costs**: the staff of the winter (P-74), the power of the open lifts, grooming, the water and the electricity of the
  snow cannons, 3 % of the price of all that is built each year, and offices. A first resort of 15 million earns up to a
  third of its price in a good winter, and loses money in one without snow. Simulated, a whole ready-made resort earns 2 to 11 million in most winters, a half built
  one 2 to 8, and one built to 20 % -1 to +4. Without snow they lose up to 7, 5 and 2.5 million.

- **P-20 How the hours are shown** for REQ-47: they are only seen, and change no rule. A day goes from nine in the morning to
  the next one, and all its hours last the same. When the days fly by the light does not change (P-01).

- **P-21 Saved game** for REQ-44 and REQ-60: the game saves by itself, and opens on the resort where the player left it,
  with the time stopped. There is one saved game: a new game replaces it, after a second press of the button.

- **P-30 Start of a new game** for REQ-11 to REQ-14: one screen opened by one button, with the presets (P-03), the
  mountain and the share already built first, and all the sliders one press away. The sliders
  hold for the whole game (Q-07). The very first game opens on an empty mountain without asking anything.
- **P-31 Share already built** for REQ-11: the share of the lifts of the generated resort, with their runs. The town
  grows with it, from the village to the whole town (P-42).

- **P-22 Manual control** for REQ-61: boxes, all ticked at the start, among them opening, grooming and the price of the lifts.
  A run can be opened by hand from 5 cm of snow. A run opened early, or that needs the groomers by 50 % or more, keeps 60 % of the opinion of its snow
  and has 1.5 times as many accidents. Simulated, grooming nothing costs more than it saves: 0.6 million Flakes less a winter, 4 points of satisfaction less and
  40 % more accidents. To leave only some runs to the snow is the real choice.
- **P-23 Price chosen by the player** for REQ-61: against the price the game would set, a price 10 % higher brings about
  7 % fewer people. A dearer price also costs satisfaction, and a cheaper one never brings more than 1.5 times the people. Simulated, the price of the game is close to the best one: 40 % less earns
  about the same with a quarter more visitors, and twice as much earns about a fifth of it. Who leaves it automatic loses nothing.
- **P-24 Loans** for REQ-14: 1 million at a time, up to 5 million and 30 % of what is built on the mountain, at 5 % a year over 10 years.
- **P-25 Night at the resort** for REQ-56: the lifts run from 9:00 to 17:00. The queues then leave, the skiers go down, and nobody is left at 17:30.
  It is only seen, and changes no figure. The weather and the visitors change at 9:00.
- **P-40 Look of the town** for REQ-30: seen from above at an angle (isometric), apart from the piste map, with the snow,
  the weather and the light of the same day. The player opens it with a button, and the time goes on.
- **P-41 What the town gives** for REQ-30, REQ-42 and REQ-60: 14 buildings with eight services. Beds and places to park
  limit how many visitors come, the others change their satisfaction and what they spend. Buildings are planned at any
  time and built in some days of works, as lifts are, beside a road. Nothing has to be managed after that.
- **P-42 Town at the start** for REQ-11: a village of about 1100 beds on an empty mountain, a town of about 4100 beds
  with a whole resort, and in between for the shares in between (P-31). With the village only, a large mountain has about half of the visitors it could have.
- **P-43 Town on the piste map** for REQ-22 and REQ-30: the town painted at the bottom of the map has more or fewer
  houses with the beds that are built, from the church and the station of the lifts alone to about 12000 beds. It shows
  how large the town is, not the place of each building of the town view.
- **P-44 What is seen in the town** for REQ-39: cars, buses, a snow plough, a sleigh, people with a reason to go somewhere,
  skaters, smoke and birds, by day and by night. It follows the hour, the season, the weather, the visitors and what is
  built. It is only a picture: it costs nothing, gives nothing and cannot be clicked.
- **P-50 Figures of the wear** for REQ-14, REQ-60 and REQ-68: a lift lasts about 3 to 5 winters between two overhauls, which are done
  in summer by themselves. Short repairs take 1 or 2 days, long ones 4 to 10. A worn lift breaks down about five times more
  than a new one, and one that is never overhauled goes on but breaks down more and more. A repair always takes whole days.
- **P-51 Costs of the repairs** for REQ-68: 5 % of the price of the lift for an overhaul, 0.2 % for a short repair and 1.5 % for a
  long one, and 500 Flakes for the call. Simulated on six ready-made resorts over six winters: up to about 24 breakdowns
  a winter, and 0.04 to 3 million a year, beside an upkeep of 3.2 to 4 million.

- **P-60 Neighbors on the map** for REQ-65: an area has one neighboring resort beside it or two, one on a side at most,
  always the same for the same area. A yellow signpost at the edge of the map names the next resort. The first press creates its mountain
  while the resort of the player lives on, then the map slides there. Its lifts and runs are pale: they are not the ones
  of the player.
- **P-61 Neighbors that wait** for Q-16: they are invented, do not compete for skiers, and wait to be bought or merged.
- **P-62 Behind the ridge** for REQ-66: every area has one resort in its opposite valley. A signpost at the top of the map
  leads there, over the ridge, and the map turns over like a sheet of paper. The same summits are seen from behind, left
  and right swapped, and the slopes, the exposure and the sun are those of the other side.
- **P-63 Snow by the hour** for REQ-53: the sun loosens the east first and softens the west last, from its place in the
  sky, with the temperature, the clouds and the date. The skiers judge the mean of the day. Their opinion is 90 % for
  packed, 80 % for soft, 75 % for hard, 55 % for wet and 45 % for icy snow. Simulated over six winters on three mountains
  facing each side, against a snow without hours, the visitors stay within 2 %, their satisfaction within 1 point and the money of the resort within
  0.3 million Flakes a winter, with 3 to 10 % fewer accidents.
- **P-64 Buying a neighbor** for REQ-62: a resort is bought at once, in any season, with its lifts, runs and town. It
  costs 30 % of what they cost to build, less when it earns less: 80 % of this price when it looks at the west and 60 % at the south, where the
  sun takes the snow sooner, and 70 % of it behind the ridge, where the runs are steeper and draw fewer beginners. Simulated on thirty areas that look at the east, that is
  15 to 36 million Flakes beside the first resort and 12 to 18 million behind the ridge. Over six winters on six areas, a resort beside the first one
  is paid back in 6 to 10 winters, and the one behind the ridge in 8 or 9. On the two areas with the least snow it takes up to 44 and 33 winters without
  snow cannons. It cannot be sold again.
- **P-65 Merging with a neighbor** for REQ-62: free, once the reputation of the first resort is 70 %, which most developed ones
  reach after a winter or two. The former owners keep 15 % of what the resort earns, for good, and less in the same proportion as the price: 8 % behind the ridge of an area that looks at the east. Simulated on six areas: 0.8 to 1.5 million Flakes
  a year beside the first resort and 0.4 to 0.7 behind the ridge. What is left to the player goes from a loss of 0.3 to a gain of 2.2 million a year beside it, and from nothing to a gain of 1.4 behind the ridge. It is run like one that was bought.
- **P-66 Linking resorts** for REQ-62: a cable between the lifts of a neighbor and those of the first resort, over the
  ridge or over the edge of the map, or a path where the lifts meet. One pass, and skiers go both ways. Simulated on six
  areas: a gondola over the ridge costs 10 to 18 million Flakes, paid back in 2 to 9 winters; a cable car to
  the side costs 27 to 29 million, and takes 15 to 26 winters. Wind and closed runs stop a link on 13 to 99 % of
  the days of winter. On thirty areas, every resort behind the ridge can be linked at once, and 23 of the 51 on a side need a lift nearer to the other one first.
- **P-67 Free mountains** for REQ-62: about four areas in ten have a side without a resort. It has a mountain with a
  village, which the player opens for 3 million Flakes and builds from nothing. Left as it is, it costs 0.6 million a
  year. Building there costs the whole price of the lifts, where a resort is bought for 30 % of it at most: it is the way to grow
  step by step, and to choose where the lifts go.
- **P-68 Thirteen events** for REQ-14 and REQ-69: thirteen things can happen in winter, one at a time, 6 to 7 a winter: six troubles, two good
  surprises, and five proposals with a chance of failure. Each one has a real reason, such as a thaw, a storm or the school
  holidays. Never answering costs about 5 % of the
  money over four winters. Always accepting earns as much as no event at all, with 2 to 5 % more visitors
  ([Events](game.md#events)).
- **P-69 A postcard, never an order** for REQ-60 and REQ-69: an event comes as a postcard on the map, with a picture and two
  answers. The time goes on and no answer is needed: a trouble ends by itself, and a proposal goes elsewhere. A box of the
  automatic rules makes the time stop at each event, for those who want to decide.
- **P-70 Sounds of paper and of the mountain** for REQ-85: the interface sounds like a paper map, and the resort like real objects of a
  mountain, with no electronic beep. What is around the player follows the weather, the hour and what is at work, so that the state of
  the resort is also heard. Two volumes, music and sounds, are kept for the device
  ([Sound and music](game.md#sound-and-music)).
- **P-71 Music with rests** for REQ-85: five quiet pieces for zither, guitar, accordion and music box, chosen by the season, the hour and
  the place. 45 seconds of only the mountain separate two pieces, so that long games do not tire.

- **P-72 Five mountains made by hand** for REQ-12 and REQ-23: invented ones, each with its own way to play. Honeydale is
  gentle, for families and for a first game; Cloudmere is high, with its village on a plain by a lake; Emberhill is a volcano alone;
  Needlegate is steep, for good skiers; Sunledge is sunny, over a wall to climb first. Simulated over six winters, three times each,
  with a whole resort, the runs are open 30 to 141 days a winter in Honeydale, 11 to 124 in Emberhill, 65 to 138 in Sunledge and 129 to 145 in the two others. Honeydale earns 7 million Flakes
  a winter on average and loses money in one out of six. With fan guns on all its runs, for 32 million Flakes, it is open 105 to 143 days and earns every winter.
  Its summit is the lowest, but its village is at 1700 m: 400 m lower, it was open 43 days on average and lost money in nearly half of the winters.
  Emberhill is the hardest: it loses money in more than a winter out of four, and in nearly all of them when only 20 % is built. Sunledge and the two others nearly never do. They are drawn by the game from numbers in the code
  ([Mountains made by hand](game.md#mountains-made-by-hand)).
- **P-73 Choice of the mountain** for REQ-12: six folded maps on the first page of a new game, the random mountain first. A
  mountain made by hand never changes, and its number gives other winters and neighbors. Another value on a slider of the
  mountain makes a random one of it.
- **P-74 Staff of the winter** for REQ-14, REQ-60 and REQ-67: lift crews and groomer drivers sign for the whole winter and are
  paid whatever is open, so a winter without snow costs more. Four winters in ten have too few workers, never the first one. The game raises
  the pay by up to 15 % by itself, which is not enough in the worst winters. The player can take the pay over, from 80 to 150 %.
- **P-75 Too few people** for REQ-67: the lifts that matter least close and the runs that need it least are not groomed, chosen by the game each day.
  Visitors also find the welcome worse. A small resort never lacks anybody: some people live there
  ([Staff](game.md#staff)).
- **P-76 Life of the workers** for REQ-67: they live by themselves: the player only chooses the pay for all, and looks at them on a card. Tired people do less and are off more
  often, the mood changes the opinion of the visitors, and some workers come back the next winter with their skill.
- **P-77 Guide of the first minutes** for REQ-80, REQ-81 and REQ-86: a pencil draws on the map the way of a first lift and of a first run, and circles what to
  press, with one short note at a time. It follows what the player does, never stops the game, closes with one press and comes back with a box of the
  automatic rules. It is kept per device, and who already played does not get it ([First minutes](game.md#first-minutes)).
- **P-78 Queue on the road** for REQ-32: the road takes a number of cars a morning, fewer under the snow. Beyond, a queue costs time and a
  part of the opinion, and some people turn back. The weight of the road is a slider of its own ([Road access](game.md#road-access)).
- **P-79 Three heights to park** for REQ-32: the town keeps its car parks, and one more place is on the road in the valley and another one at the
  end of the road above the town. The player only chooses how large they are. The one on the heights is a second
  entrance of the ski area when a lift starts near it, which helps a low resort in a winter with little snow.
- **P-80 Shuttles** for REQ-32 and REQ-60: they serve the valley, the far car parks of the town and the heights. The game sends those that are
  needed, and the player can choose their number.
- **P-81 Roads of the map** for REQ-32: every area has a road at both ends of its valley and one up to the heights, steeper where
  the ground asks for it, and the vehicles of the day drive on them.
- **P-82 Patience of the bank** for REQ-15: a resort in debt has until the end of the first winter that ends at least 120
  days later, then it is bankrupt. The time stops at the first day of the debt and 30 days before the last one. The game does not
  borrow by itself, and a lost game is lost for good. A slider sets the patience ([Bankruptcy](game.md#bankruptcy)).
- **P-83 Stamp booklet** for REQ-15 and REQ-81: twelve goals, shown as the stamps of the mountain huts, with levels in blue,
  red and gold. Half of them always have a next level, twice higher. They give nothing but the stamp ([Stamp booklet](game.md#stamp-booklet)).
- **P-84 Share of the snowboards** for REQ-37 and REQ-50: 18 to 24 % of the visitors of a level are on a snowboard, more among friends, fewer in
  families. Drag lifts and icy snow please them less than those on skis, so that the type of a lift matters for them ([Visitors](game.md#visitors)).
- **P-85 Gear rental** for REQ-30, REQ-37, REQ-50 and REQ-60: a rental shop has skis and snowboards for 400 people, and the game shares them between
  both. A day costs 22 or 26 Flakes and the resort gets 35 % of it. Who finds nothing left loses 4 tenths of the opinion of
  the day, and the player only chooses how many shops to build. Simulated over six winters against a town without any, the shops bring
  0.6 to 1.4 million Flakes more a winter to a whole resort, 0.2 to 0.4 to one built to 20 %, and 10 to 13 points of satisfaction ([Visitors](game.md#visitors)).
- **P-86 Moving carpet** for REQ-28: 400 m at most, as the longest real ones, at 0.7 m/s and up to 25 %, always in a straight line. The
  game suggests it beside the town on gentle slopes. It is the dearest lift on the snow for its length, and in exchange it runs in the wind, needs
  no snow on its way and is easy on a snowboard ([Types of lifts](game.md#types-of-lifts)).
- **P-87 Courses of the ski school** for REQ-30, REQ-38, REQ-50 and REQ-60: five courses on skis and on a snowboard, for children and for adults, each with its own badge, from the
  mitten to the igloo and from the signpost to the summit. A school has 250 places, a day costs 38 or 45 Flakes and the resort gets 25 % of
  it. A moving carpet makes beginners learn faster. The player only builds schools and opens the runs they need ([Ski school](game.md#ski-school)).
- **P-88 Snowpark** for REQ-33 and REQ-50: one park of 200 by 50 m on a run of 8 to 38 %, moved whenever the player wants. Eight features from the box to the
  halfpipe, for 12 000 to 400 000 Flakes, built in the next night, each with the snow it needs. The jumps close over 60 km/h. A small park pays for
  itself in a winter or two; a large one is a luxury that draws visitors ([Snowpark](game.md#snowpark)).
- **P-89 Torchlight evenings** for REQ-54 and REQ-60: each Friday of the school holidays in winter, torches at 20:00 on the longest way down to
  the town, then 45 minutes of fireworks. An evening costs 8 000 Flakes and gives back to those who stay a quarter of what their day
  lacked. Gusts over 50 km/h cancel it. The time slows down for 30 s to show it, which a click on a speed skips ([Torchlight evenings](game.md#torchlight-evenings)).
- **P-93 Major events** for REQ-48: the start and the end of the winter, a warning of the bank and the bankruptcy stop the time at every speed.
  An event and the first open run of a winter stop it when the days fly by, and the player can ask it to stop at each event at
  every speed (P-69).
- **P-90 Danger of avalanches** for REQ-55: the European scale from 1 to 5 with its colors. One level a day for the whole area, from the
  fresh snow, the wind, the thaw, the rain and the steepness of the mountain. It makes the event that closes the steep
  runs possible, and closes the ski routes only ([Calendar, snow and opening](game.md#calendar-snow-and-opening)).
- **P-99 Grooming need** for REQ-59: a need from 0 to 100 % for each run, groomed away in the night. The groomers go by themselves where it is the
  highest (REQ-60), and a run is rough from 50 % in the morning only. A badge on each open run shows its snow and its need. Simulated
  over five winters on six ready-made resorts, 2 to 9 % of the open runs are rough, with a spare groomer or without (P-96), and satisfaction and visitors stay as without this
  rule ([Calendar, snow and opening](game.md#calendar-snow-and-opening)).
- **P-96 Price and start of the groomers** for REQ-73 and REQ-60: a machine costs 350 000 Flakes and gives back half of it, a garage 600 000 Flakes and 8 days of
  works. They go out by themselves. An empty mountain starts with one machine and its garage, a resort that is built with those it needs and a spare one,
  and so does a game saved before. A run steeper than 40 % takes 30 % more work. Simulated over five winters on six ready-made resorts, they cost 0.6 to 1.1 million Flakes, 7 to 9 % of the open runs are rough with the exact number of machines and 2 to 4 % with a spare one ([Snow groomers](game.md#snow-groomers)).
- **P-97 Groomers seen at night** for REQ-74: from 18:00, or 22:00 after the torches and the fireworks, for 4 to 8 hours, from the town and back. They are only seen,
  in winter, and not when the days fly by.
- **P-100 Crowding** for REQ-58: five levels, nobody, quiet, moderate, busy and too crowded, as dots on the badges of the runs and of the lifts. A run
  suits 70 skiers by hectare when it is green, 45 blue, 30 red and 15 black, the order of magnitude of ski area planners, on a width of 30 m. Beyond, accidents rise up to 3 times.
  Simulated over the first winter of six ready-made resorts, 1 to 10 % of the open runs are too crowded on a day, and there are 1 to 12 % more
  accidents ([Visitors](game.md#visitors)).
- **P-91 Ski routes** for REQ-34 and REQ-55: a run of its own kind, drawn as the others, for 10 Flakes a meter, without grooming, snow
  cannons or snowpark. It needs 30 cm of snow, and closes from level 4 of the danger of avalanches, or from level 3 when it is steeper than 58 % (30°),
  as the scale advises against steep slopes at this level. About half of the ready-made resorts have one or two, as their ground decides ([Ski routes](game.md#ski-routes)).
- **P-92 Cross-country ski trails** for REQ-35: groomed loops of 1 km or more on gentle ground, from a road or the town, for 30 Flakes a meter. They open
  with 15 cm of snow, whatever the wind, the avalanches and the staff do. They have day visitors of their own, and the guests of the
  town use them when no lift runs. They pay themselves back in one to three winters. The player opens and closes none by hand. About
  half of the ready-made resorts have one or two, as their ground decides ([Cross-country ski trails](game.md#cross-country-ski-trails)).
- **P-94 Avalanches on the map** for REQ-57: they are only seen, and change no rule. They come with the danger of the day, by day,
  away from all that the player built, and are left out at the speeds where nobody could follow them ([Avalanches on the map](game.md#avalanches-on-the-map)).
- **P-95 Blasting lines** for REQ-36: the player draws a cable of 100 m to 2.5 km over steep slopes, for 120 Flakes a meter and 60 a
  charge. It works by itself on the mornings when the danger of avalanches is 3 or more, and the ski routes and steep runs within 400 m of its charges
  stay open. The player can take it over, line by line. Ready-made resorts have none ([Blasting lines](game.md#blasting-lines)).
- **P-101 Closing by hand and dangerous runs** for REQ-60 and REQ-87: any built lift or run can be kept closed without unticking a box. By
  itself, a run closes for the day with two hours of ice on a slope over what the skiers of its level hold on: 12, 21, 34 and 55 %
  from green to black. The box that turns it off leaves the run open, rough and with more accidents ([Opening](game.md#calendar-snow-and-opening)).

## Open questions

None of them blocks the first playable version (REQ-02).

- **Q-07 Can the sliders change during a game?** *Recommended:* the player can change them, except those that only set
  the start, such as starting cash. None changes during a game now (P-30).
- **Q-08 What does "developed to a chosen percentage" measure?** Options: share of the possible lifts and slopes; also
  the town and the equipment. *Recommended:* lifts, slopes and town together, with matching running costs and debt.
  The game counts the lifts with their runs, and the town (P-31, P-42).
- **Q-10 Which automations exist besides opening, grooming, the price of the lifts (P-22), snow making (P-10),
  the overhauls of the lifts (P-50), the time that goes on during the events (P-69), hiring (P-74) and blasting (P-95)?** No candidate now.
- **Q-12 Does the player choose the calendar?** School holidays and the season depend on the country and the hemisphere.
  *Recommended:* one invented northern calendar first (P-04).
- **Q-13 Which platform comes first?** The repository builds for desktop, Android, iOS and web. Drawing slopes with a
  finger or with a mouse asks for a different interface. *Recommended:* design for desktop, keep touch possible.
- **Q-14 Can the player keep several resorts?** The game saves by itself, one resort only (P-21). Options: one resort;
  a few places to choose from at the start. *Recommended:* one for now; the screen of a new game (P-30)
  could show the places.
- **Q-16 Do the neighboring resorts compete for skiers?** *Recommended:* no, they only wait to be bought or merged (P-61).
- **Q-19 Where does the water of the snow cannons come from?** Options: it never lacks; the river and the lake give a
  limited amount; the player builds reservoirs. *Recommended:* it never lacks until the budget is there, then reservoirs.
- **Q-21 What else do visitors pay for?** They pay the ski pass (P-23), the equipment they rent (P-85), the lessons (P-87), the shops and
  the beds. *Recommended:* nothing more for now.
- **Q-22 Does fog close lifts or keep skiers away?** Real fog does both. Options: it is only seen (P-16); it makes the
  skiers less satisfied; it also slows or closes some lifts. *Recommended:* only seen until the visitors are there.

## Not now

- Hand-written scenarios (REQ-10).
