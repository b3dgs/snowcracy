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

### The piste map

- **REQ-20 Main view.** The piste map, in the style of a printed ski resort plan, is the main view of the game. The
  player works on it: it is not only a picture.
- **REQ-21 Building on the map.** On this map the player chooses where the lifts and the slopes go, and sets the level
  of each slope.
- **REQ-22 Look.** The look is that of the approved map prototype: its snow, peaks, rock, trees, distant mountains,
  town, and slope shapes and colors.
- **REQ-23 Made by the game.** The game generates its maps itself, in Java. No external tool and no ready-made picture.
- **REQ-24 Consistent slopes.** Slopes follow the shape of the mountain, and can merge and split on the way.

### The town

- **REQ-30 Town view.** A special view develops the resort town: buildings, accommodation, food, parking, bus link and
  so on.

### Time and seasons

- **REQ-40 Calendar.** The calendar is like the real one: 365 days a year, with snowfalls, periods without snow and so
  without skiing, storms, changing snow quality, and school holidays.
- **REQ-41 Active phase.** Time runs continuously when there is something to do: there is snow, there are workers, and
  the resort can be managed (lifts, slopes, buildings).
- **REQ-42 Quiet phase.** When there is nothing to do, with no snow and nothing special to plan, time is skipped as
  needed or runs continuously at a very high speed.
- **REQ-43 Speed set by testing.** The length of a game year is found by playing and adjusted to what is fun. The
  speeds are data, never values spread in the code.
- **REQ-44 Two kinds of players.** The game is fun with 10 to 15 minutes to play, and does not become too repetitive
  over hours.

### Skiers

- **REQ-50 Live information.** The player sees live information on the skiers: satisfaction, money, ski level, rented
  or own equipment, family size.

### Management

- **REQ-60 No micromanagement.** Work follows rules by default. For example, slope maintenance is automatic: the player
  never has to send a worker.
- **REQ-61 Manual control on request.** The player can untick each automation later, to control it by hand.
- **REQ-62 Growing beyond the resort.** Depending on the map, the resort grows by linking to another existing resort,
  bought or merged, or into a free area.

### Texts and technology

- **REQ-70 Translatable.** Every text can be translated, the names written on the map included. No language is written
  in the code.
- **REQ-71 Engine.** The game is written in Java with LionEngine v11.

## Proposed

- **P-01 First speed to test.** One winter week lasts about one minute. Ten to fifteen minutes then cover 10 to 15
  weeks. This is a starting point for REQ-43, not a target.
- **P-02 First list of sliders** for REQ-14:

  | Group | Sliders |
  |---|---|
  | Weather | Snowfall, warm spells, storms, how much winters differ |
  | Money | Starting cash, running costs, ticket income, loan interest |
  | Equipment | Breakdown frequency, repair cost, wear |
  | People | Number of visitors, how demanding skiers are, how easy it is to hire |
  | Random events | How often they happen, how serious they are |

- **P-03 Presets.** Three presets, Relaxed, Balanced and Realistic, set all the sliders at once. Each slider can still
  be changed afterwards.

## Open questions

### Needed first

- **Q-01 When are lifts and slopes built?** REQ-41 puts building in the active phase, with snow. Real resorts mostly
  build in summer, which REQ-42 passes quickly.
  Options: build at any time; build in summer only; plan at any time, with the works done in summer.
  *Recommended:* the last one. It is realistic, and gives the quiet phase one short, useful stop.
- **Q-02 What does the quiet phase allow?** The owner's note reads "nothing special to plan, expected the town". It is
  understood here as "except the town": the town can still be developed.
  *Recommended:* confirm this reading.
- **Q-03 How are skiers followed at high speed?** At the speed of P-01 a whole day lasts under 9 seconds, too short to
  follow one skier.
  Options: a slower speed the player can choose, and a pause; only totals and averages; a detailed day from time to time.
  *Recommended:* pause and several speeds, with totals at high speed and individual skiers at low speed.
- **Q-04 What if the level does not fit the slope?** The player sets the level (REQ-21), but the ground has a real
  steepness.
  Options: refuse a wrong level; accept it with consequences; suggest a level and let the player change it.
  *Recommended:* suggest, let the player change it, and make a wrong level cost satisfaction and safety.
- **Q-05 What is in the first playable version?**
  *Recommended:* one random map, placing lifts and slopes, one winter with snow and visitors, and a simple budget. Then
  the town, the automations, and the links to other resorts.

### Needed later

- **Q-06 Can the player lose?** Options: bankruptcy ends the game; debt limits what can be done; a setting decides.
  *Recommended:* a setting.
- **Q-07 Can the sliders change during a game?** *Recommended:* the player can change them, except those that only set
  the start, such as starting cash.
- **Q-08 What does "developed to a chosen percentage" measure?** Options: share of the possible lifts and slopes; also
  the town and the equipment. *Recommended:* lifts, slopes and town together, with matching running costs and debt.
- **Q-09 How many ready-made ski areas, and are they invented?** *Recommended:* invented areas, since the name or plan
  of a real resort may need permission.
- **Q-10 Which automations exist besides slope maintenance?** Candidates: opening and closing slopes and lifts, snow
  making, hiring, repairs, prices.
- **Q-11 Is snow making in the game?** It has not been discussed, and it changes the weight of periods without snow.
- **Q-12 Which calendar applies?** School holidays and the season depend on the country and the hemisphere.
  *Recommended:* one invented northern calendar first, kept in a data file.
- **Q-13 Which platform comes first?** The repository builds for desktop, Android, iOS and web. Drawing slopes with a
  finger or with a mouse asks for a different interface. *Recommended:* design for desktop, keep touch possible.
- **Q-14 How does the game save?** Options: automatic, by hand, or both; one or several games. Short sessions
  (REQ-44) need at least an automatic save on exit.
- **Q-15 How does the town look?** Options: the style of the piste map, or another flat view, until the isometric view
  below is possible.
- **Q-16 Who are the neighboring resorts?** They may compete for skiers, or only wait to be bought or merged.
- **Q-17 Sound and music.** Nothing is defined.

## Not now

- Hand-written scenarios (REQ-10).
- An isometric view of the inside of the resort. The engine must be extended first.
