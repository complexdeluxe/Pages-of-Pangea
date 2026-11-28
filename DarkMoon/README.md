# Dark Moon (Java Swing)

Remake of the 2026 AP CSP Create Task (`APCreateTask.py`). Dodge everything until the song ends.

What's in it: a main menu (keyboard or mouse), five difficulties with their own songs and exact stage times, Practice mode, 21 sub modes, Infernal, Eternity/Masochist, red spawn warnings, and every accepted obstacle from the planning doc. 2 player obstacles and sub modes come later.

New to Java? Read **JAVA_GUIDE.md** first. Every `.java` file also starts with a comment block explaining what it does, and the code is commented line by line wherever Java does something Python doesn't.

## Play it in a browser
**https://complexdeluxe.github.io/Pages-of-Pangea/DarkMoon/** (no download). See "How the web version works" at the bottom.

## Run it
- **Windows:** double-click `run.bat`. It builds the game with the JDK in `..\oracleJdk-27` (or Java on your PATH) and starts it.
- **VS Code:** open this `DarkMoon` folder and run the "Dark Moon" launch configuration. The working folder has to be `DarkMoon`, or the game won't find `assets/`.

## Controls
| Where | Key | Action |
| --- | --- | --- |
| Menu | W / S (or arrows) | Move up / down |
| Menu | A / D (or arrows) | Change difficulty, or switch sub mode column |
| Menu | Space / Enter | Toggle / Play |
| Menu | Mouse | Hover to select, click to toggle or play (left/right half of Difficulty goes back/forward) |
| Game | A / D | Move left / right |
| Game | Space | Jump (works in the air too) |
| Game | S (hold) | Fall faster |
| Game | W | Dash the way you last moved (short invincibility) |
| Game | P or Esc | Pause (Q while paused = back to menu) |
| End screen | R / Enter | Retry / back to menu |

## Difficulties
| Difficulty | Song | Stages | Length |
| --- | --- | --- | --- |
| Easy | DarkMoon OST - Easy Mode | 4 | 1:54 |
| Normal | DarkMoon OST - Normal Mode | 7 | 3:21 |
| Hard | DarkMoon OST - Hard Mode | 10 | 4:27 |
| Eternity (clear Hard to unlock) | DarkMoon OST - Eternity Mode | 11 | 5:16 |
| Masochist (Eternity + Infernal) | DarkMoon OST - Masochist Mode | 16 | 7:26 |

Stage times, DS windows (spikes), breaks and obstacle lists are all in `src/darkmoon/DifficultyList.java`, written to look like the planning doc. Every difficulty starts with a ~6 second **Stage 0** that shows the active sub modes. The last 2 stages of every difficulty are the endgame: "The End draws near...", the blue dash trail, and longer dash invincibility.

Normal stages 5-7 and every Hard and Eternity stage allow every obstacle for now, until the planning doc gives them their own lists. Masochist plays stage 14 twice (split by the 6:27 break) and ends on stage 15.

**Practice mode** (menu): you can't die. Every time something touches you, the death counter (where the score normally is) goes up and the screen flashes red. Nothing is saved.

**Dev mode:** in the main menu only, hold `|` and `~` together and type the code into the popup. Everything unlocks (Eternity, and anything added later) and no scores or unlocks are saved until you close the game. It can't be turned on during a run.

## Sub modes
Sub modes marked **+** are the extra-hard ones. The last column is what changes when Infernal is on (those show in red in the menu).

| Sub mode | Effect | With Infernal |
| --- | --- | --- |
| Bed of Spikes | Spikes stay up on the floor and roof. DS windows push them further in. |  |
| Chained | Chains spawn every few seconds, from the floor and the roof. |  |
| Overdrive **+** | Every obstacle moves 25% faster. |  |
| Upside Down | Gravity is flipped for the whole run. |  |
| Gravity Flicker | Gravity flips every few seconds (with a warning). |  |
| Heavy | Gravity 50% stronger, shorter jumps. |  |
| Featherweight | Gravity 50% weaker, floaty jumps. |  |
| Dash Tax | Each dash costs 25 score and has a 1.5 second cooldown. | each dash costs 75 score and has a 2 second cooldown. |
| Glass Cannon | Dash invincibility is 25% shorter. |  |
| Chain Gang **+** | Chains hold you 50% longer and drag 50% harder. |  |
| Wind | Every 10 s, a 50% chance of a 5 second gust pushing you left or right. | every 10 s there is ALWAYS a gust. |
| Blackout | Now and then the screen goes dark: only faint outlines (50%). | outlines are only 10% visible in the dark. |
| Spotlight | Only a circle around you is lit. Outside it, faint outlines (50%). | outside the light, outlines are only 10% visible. |
| Mirror | Obstacles can come from the left AND the right. |  |
| Crowded | 1 more obstacle on screen at once (2 more during DS windows). |  |
| Shrinking Arena | The floor and roof close in a bit every stage (25% by the end). |  |
| Shifty Shafts | Every shaft closes in. Closing shafts pump open and shut instead. |  |
| Revolver | Pillars are often revolving, and revolving pillars spin 50% faster. | revolving pillars spin 75% faster. |
| Starfall | Stars keep falling from the sky. | stars fall twice as fast. |
| Hardcore Stages **+** | During DS windows the spikes move in waves. |  |
| Shadow Game **+** | Dashing summons your Shadow Clone: it copies you 2 s later for 3 s. Don't touch it. |  |
| Dark Moon **+** | The moon's phase changes every 10 s. Each quarter, new and full moon cuts something by 50%. |  |
| **Infernal** | Every sub mode at once (Heavy and Featherweight cancel out). Eternity + Infernal = Masochist | |

**Tiers:** 5+ sub modes = **Expert**, 10+ = **Master**, 15+ = **Legendary**. Any **+** sub mode adds a "+" (Expert+). The buttons under Infernal pick random sub modes for each tier.

**Score:** every sub mode gives +10% score, every **+** sub mode +20% (added together). Infernal gives x5 instead.

Every combination of difficulty and sub modes has its own high score (`save/darkmoon.properties`). The numbers for each sub mode are constants at the bottom of `SubMode.java`.

## Obstacle caps
How many obstacles can be on screen at once, per stage (set with `caps(...)` in `DifficultyList.java`):

| Difficulty | Stage caps |
| --- | --- |
| Easy | 2, 2, 3, 4 |
| Normal | 2, 3, 4, 3, 5, 5, 5 |
| Hard | 3, 3, 4, 4, 5, 5, 6, 6, 6, 6 |
| Eternity | 4, then 5 until the break, 6 after it, 3 in the last stage |
| Masochist | 6 (the original) |

Crowded adds 1 (2 during a DS window). Fields (Inverse, Slow, Speed, Dark Aura) don't count: they have their own cap of 1 field per 3 obstacles, and can overlap other obstacles.

## Obstacles
A red glow on the edge of the screen (or the top, for things falling from the sky) shows where the next obstacle will come in. All obstacles are 25% bigger than in round 3 (floating and bouncing shapes 50%, revolving pillars 33%), shafts are 20% longer and lasers are thicker. Sizes are the `SIZE_` constants at the top of `ObstacleSpawner.java`.

| Obstacle | File |
| --- | --- |
| Upper/Lower Pillar, Upper/Lower Revolving Pillar (a bar spinning around its middle, so one end is always showing) | `PillarObstacle.java` |
| Crusher (from the roof or the floor: shakes, then slams to full length) | `CrusherObstacle.java` |
| Gap, Rising/Falling Gap, Zigzag Gap, Piston Gap, Shaft, Split Shaft, Closing Shaft | `GapObstacle.java` |
| Floating Square, Floating Star | `FloatingShapeObstacle.java` |
| Bouncing Square (bounces on the floor) | `BouncingSquareObstacle.java` |
| Homing Star, Comet, falling stars (Starfall) | `StarMissileObstacle.java` |
| Square Revolution, Star Revolution (4+ items) | `RevolutionObstacle.java` |
| Saw Blade | `SawBladeObstacle.java` |
| Laser (blinks a warning, then fires) | `LaserObstacle.java` |
| Chain (floor or ceiling: slows 50% and drags you) | `ChainObstacle.java` |
| Central, Moving and Crumbling Boulder (solid, don't kill) | `BoulderObstacle.java` |
| Inverse Field, Slow Field, Speed Field, Dark Aura | `FieldObstacle.java` |
| Shadow Clone (Shadow Game sub mode) | `ShadowCloneObstacle.java` |
| Spikes (floor and roof) | `Spikes.java` |

All sizes and speeds are set in `ObstacleSpawner.build()`, using "intensity" the way the original used `app.stage`.

## Where things are (`src/darkmoon`)
| File | What it does |
| --- | --- |
| `DarkMoon.java` | Starts the program (and has a Java primer at the top) |
| `GamePanel.java` | The game loop: 60 updates a second, scales the 400x400 world to the window, turns mouse clicks into world positions |
| `Screen.java` | Interface for "something that fills the window" |
| `MenuScreen.java` | Main menu |
| `GameScreen.java` | One run: the old `onStep()` lives here now |
| `RunSettings.java` | What was picked in the menu (difficulty, sub modes, Infernal, Practice) |
| `Difficulty.java`, `StageInfo.java`, `DangerWindow.java` | What a difficulty is made of |
| `DifficultyList.java` | **The actual difficulties. Edit this one.** |
| `SubMode.java` | The sub mode list and their numbers |
| `PlayerModifiers.java`, `GameEffects.java`, `Arena.java` | How sub modes and obstacles change the player, the game and the play area |
| `DevMode.java` | The dev code |
| `ObstacleType.java`, `ObstacleSpawner.java`, `Obstacle.java` + subclasses | Obstacles |
| `Player.java` | Movement, jump, fast fall, dash, chains, inverse gravity |
| `Theme.java`, `ClassicTheme.java` | Every color the game uses (make new themes here) |
| `Input.java`, `Controls.java`, `Audio.java`, `SaveData.java`, `Hud.java`, `Colors.java`, `Assets.java` | Helpers |

## Audio
Java can't play mp3 by itself, so `lib/jlayer-1.0.1.jar` (JLayer, a small open-source mp3 decoder, LGPL license) decodes the mp3s in `assets/audio`, and Java plays the result. All the game code is plain Swing. The game clock follows the music, so stage changes stay in time with the song.

## How the web version works
Browsers can't run Java by themselves. **CheerpJ** (free for personal projects, by Leaning Technologies) is a Java runtime written for the browser: the web page loads it, and it runs the exact same `.jar` file you'd run on your computer.

1. `build_web.bat` (or `build_web.sh`) compiles the game into `web/darkmoon.jar`. Run it again after changing the code, then push to GitHub.
2. `index.html` (in this folder) is the web page. It loads CheerpJ, then runs `darkmoon.DarkMoon` from `web/darkmoon.jar` and `lib/jlayer-1.0.1.jar`. In CheerpJ, `/app/...` means "a file on this website", so `assets/` and the jars are read straight from the repository.
3. GitHub Pages hosts the repository as a website (repo **Settings > Pages > Deploy from a branch > main / (root)**). Any `index.html` becomes a page, so this folder's page is at `.../Pages-of-Pangea/DarkMoon/`.
4. The page passes a few settings to Java (like `java -D...`): `darkmoon.web=true` (full-page window, Esc doesn't quit), `darkmoon.assets` (where the songs are) and `darkmoon.save=/files/darkmoon` (high scores are saved in the browser's own storage).

The first load downloads CheerpJ (a few MB) and the song, so it takes a few seconds.
