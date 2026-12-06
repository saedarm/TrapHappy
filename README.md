# Trap Happy

A funny 3D board game for 1 player and 1–3 bots, in the spirit of the old mouse-trap board games, except you are the mouse. Mice roll around a board on a kitchen table. Some spaces add a piece to a rollercoaster contraption in the middle of the board. Other spaces are Launch Pads: a giant boot kicks you onto the contraption and you ride it in first person, dodging marbles, ducking a swinging boot, jumping gaps and tucking to make it round the loop. Survive and you collect cheese, and the cage drops on any mouse standing in a Cage Zone. Splat and you go back to the Mouse Hole, and an instant replay shows your death again in slow motion. Between rides there are Mousetrap Cards to draw, a Cheese Shop selling ride gear, and other mice to bump off their spaces. First to 18 cheese wins.

## How a game works

1. On your turn, roll one die and hop that many spaces around the 40-space loop.
2. Do what the space says (table below).
3. On a **Launch Pad**, choose: launch, or chicken out for -1 cheese.
4. **Launching:** a power meter swings. Kick when it is in the green. Kick power sets your starting speed.
5. **The ride:** the track is the launch boot, every piece built so far (in build order), then the Cage at the end. More pieces means a longer, deadlier ride that pays more.
6. **Survive:** +2 cheese, plus 1 per 2 pieces built. Every other mouse on a Cage Zone space loses up to 2 cheese to you as the cage drops on them.
7. **Splat:** lose 2 cheese and go back to the Mouse Hole.
8. **Bump:** land on a space where other mice stand (not the Mouse Hole) and each one slides back 2 spaces and gives you 1 cheese.
9. Passing the Mouse Hole pays +2. First to 18 cheese wins; after 30 rounds, most cheese wins.

### Board spaces

| Space | Count | Effect |
|---|---|---|
| Mouse Hole | 1 | Start. Passing it pays +2 cheese |
| Cheese | 9 | +1 cheese |
| Build | 8 | Adds the next contraption piece (max 12), +1 cheese |
| Launch Pad | 5 | Ride the contraption or chicken out (-1 cheese) |
| Cage Zone | 5 | If someone survives a ride while you stand here, you lose 2 cheese to them |
| Mousetrap Card | 4 | Draw a card (below) |
| Cheese Shop | 2 | Buy one item for your next ride |
| Slide | 2 | Move 3 more spaces |
| Trapdoor | 2 | Fall back 4 spaces |
| Nothing | 2 | A rare moment of peace |

### Mousetrap Cards (12-card deck, reshuffled when empty)

| Card | Effect |
|---|---|
| Cheese Heist | Steal 2 cheese from the leader |
| Banana Peel | Slip back 3 spaces |
| Spring Shoes | Roll again |
| Duct Tape | Free Crash Helmet |
| Moving Day | Swap places with a random mouse |
| Cheese Tax | Every other mouse pays you 1 |
| Express Elevator | Go straight to the next Launch Pad and decide to ride |
| Free Build | Add a contraption piece, +1 cheese |
| The Cat Woke Up | Every mouse in a Cage Zone loses 1 cheese |
| Greased Up | Free Axle Grease |
| Parachute Drop | Free Parachute |
| Butterfingers | Drop 2 of your cheese on the space; the next mouse to land there picks it up |

### Cheese Shop items (one per visit, kept until your next ride, one of each at most)

| Item | Cost | Effect |
|---|---|---|
| Crash Helmet | 2 | +1 whisker on your next ride |
| Axle Grease | 2 | Next kick launches 20% faster |
| Parachute | 3 | Fall into a gap or off the loop and float down: no cheese lost, you keep your space |
| Cheese Magnet | 4 | Next survived ride pays double |

### Contraption pieces

| Piece | What it does | What you do |
|---|---|---|
| Launch Boot | Kicks you off the tower (always first) | Time the kick |
| Big Drop | Steep 52° drop | Tuck for speed |
| Loop-the-Loop | Spring booster, then a vertical loop | Hold tuck through the loop or you fall off |
| Corkscrew | 360° barrel roll while turning | Hang on |
| Marble Stairs | Bumpy descent with bouncing marbles | Jump or change lane |
| Swinging Boot | A boot swings through head height | Duck |
| Gap Jump | Ramp then a 3.5-unit gap | Jump at the edge (needs speed) |
| Gear Grinder | Spinning gears block 2 of 3 lanes, twice | Change lane |
| Bathtub Dive | 60° dive into a bathtub, splash slows you | Stay in the middle lane |
| Marble Alley | Marbles rolling at you in a curve | Weave or jump |
| Diving Board | Gap, then a rubber duck in the middle lane | Jump, then dodge |
| Chain Lift | Added automatically when the track gets too low | Wait (clack clack) |
| The Cage | Finish line (always last) | Celebrate |

You have 3 whiskers (4 with a Crash Helmet). Each hit costs one and slows you down; losing all of them is a splat. Falling into a gap or off the loop is an instant splat (unless you have a Parachute).

### Splat replay

After a splat lands, the game pauses and plays an **instant replay**: the last 2.4 seconds before the splat from a trackside camera, then the fall and landing from a low angle, at 0.45x speed (half that again right at the moment of death), with letterbox bars and a "Squeaky vs. Loop-the-Loop" caption. It ends on a **SPLAT CAM** freeze frame where you can save the shot as a PNG to `~/TrapHappy/`. Skip with Enter/A. Settings → Game → Splat replays: every splat, only yours, or off.

## Controls

| Action | Keyboard | Gamepad |
|---|---|---|
| Roll / confirm / launch / kick / buy | Enter or Space | A |
| Chicken out / leave shop | X or Backspace | X or B |
| Menu navigation | Arrows / WASD, mouse | D-pad / left stick |
| Settings tabs | Q / E | LB / RB |
| Save splat photo (replay) | Y or P | Y |
| Change lane | A / D or ← / → | D-pad or left stick |
| Jump | Space, W or ↑ | A or up |
| Duck / tuck (hold) | S, ↓, Ctrl or Shift | Down or RB |
| First person / chase camera | C | Y |
| Bot rides: watch / fast-forward / skip | F | — |
| Pause | Esc | Start |

## UI

Palette #79 Board Game Box (navy, tomato orange, cheese yellow), bottom-row layout modelled on Balatro and Mario Kart 8, Archivo Black + Poppins. Built from the approved mockups in `mockups/`.

- **Main menu:** live contraption behind a tilted toy-box logo; PLAY, CUSTOMIZE MOUSE, HOW TO PLAY, SETTINGS in a bottom row, QUIT set apart on the right with a confirm.
- **Customize:** name, fur (6), ears (3), tail (3), hat (6), eyewear (4), scream (4); live 3D preview on a pedestal you can spin with the mouse or right stick; RANDOMIZE.
- **Settings:** Game (bots, bot rides, splat replays, ride camera), Video (fullscreen, VSync), Audio (master, music, effects, menu sounds, screams), Controls (bindings, hold/toggle duck), Accessibility (reduce motion, screen flashes, shake).
- **How to play:** three pages (board, ride, cards and shop).
- **In game:** player panel with items held, landed-on panel, dice, ROLL / LAUNCH! / CHICKEN OUT buttons, card reveal, shop, ride HUD (progress, whiskers, speedometer, warnings with blocked lanes), pause, results.
- Everything works with mouse, keyboard or gamepad; prompts switch between keyboard keys and pad buttons based on what you last touched. Fonts are generated at real pixel size, so text stays sharp from 720p to 4K.

## Running it

- **Windows:** double-click `Play Trap Happy.bat`. It builds the jar the first time (about a minute), then starts the game.
- **Terminal:** `./gradlew lwjgl3:run`
- **Jar:** `./gradlew lwjgl3:dist`, then `java -jar lwjgl3/build/libs/TrapHappy.jar`

Debug flags: `--solo` (straight into a game), `--autoplay` (a bot plays your seat), `--ride N` (start on a ride with N pieces), `--cage` (staged cage drop), `--stage card|shop|win`, `--menu customize|settings|howto|pause`, `--view chase`, `--shot file.png seconds` (screenshot then exit), `--fullscreen`, `--sim` (balance run). Window size: `-Dsize=1920x1080`.

## Project layout

```
core/      all game code
lwjgl3/    desktop launcher + runnable jar
assets/    sfx/*.wav  music/*.wav  fonts/
tools/     make_sfx.py
mockups/   menu and HUD mockups (HTML + PNG)
```

| File | What it does |
|---|---|
| `Game.java` | All rules: board, turns, building, launching and the ride physics. Plain Java, 60 Hz tick, no drawing |
| `Track.java` | Turns the list of built pieces into a rollercoaster: sampled centreline with forward/up/right frames, holes and obstacles |
| `Bot.java` | Fills the same Input a player does: ride-or-chicken decisions, kick timing, lane choice, jump/duck/tuck. `skill` sets how often it misreads a hazard |
| `Sim.java` | Headless balance run (`./gradlew core:sim`) |
| `TrapHappy.java` | Screens, input, cameras, first-person viewmodel, mouse animation, ragdoll, particles, event handling |
| `Menus.java` | Every menu screen and the in-game HUD |
| `Ui.java` | Immediate-mode widgets (buttons, rows, sliders, toggles, tabs, tiles) with focus navigation for mouse, keyboard and gamepad |
| `Theme.java` | Palette #79, type scale, corner radius, margins |
| `Replay.java` | Records each rendered ride frame and plays back the splat |
| `Art.java` | Every model built in code: kitchen, board, contraption mesh, hazards, mice and their cosmetics |
| `Sfx.java` | Sound effects, wind loop that follows speed, crossfading music |
| `Save.java` | Settings, your mouse's look, best results |
| `Input.java`, `Event.java` | Shared input struct and rule events |

## How events reach the screen

`Game.tick()` appends `Event`s (roll, hop, build, kick, warn, jump, hit, splat, splash, boost, finish, cage...). `TrapHappy.handleEvents()` turns each into sound, particles, banners, screen shake, FOV punches and slow motion. A splat starts a ragdoll that tumbles off the track and pancakes on the board.

## Cameras

- **Board:** above and outside the current mouse, looking in, so the launch tower never blocks it. On a Launch Pad it drops low and looks up at the contraption.
- **Launch:** side-on cinematic of the boot winding up, then a whip into the ride.
- **First person:** from the mouse's eyes, rolling with the track through loops and corkscrews. FOV widens with speed, head bob, speed lines, your snout, whiskers and paws in view (paws come up when you tuck).
- **Chase:** behind and above, used for bot rides and toggled with C.
- **Splat:** slow motion, orbiting the tumbling mouse. **Finish:** swings round to the front of the mouse. **Cage drop:** above the trapped mice.

## Tuning constants (top of `Game.java`)

| Constant | Value | Effect |
|---|---|---|
| `WIN_CHEESE` | 18 | Cheese to win |
| `G` | 22 | Gravity along the track |
| `DRAG` / `DRAG_TUCK` | 0.019 / 0.008 | Air drag upright / tucked |
| `MIN_SPEED` | 7 | Conveyor floor speed (keeps gaps jumpable) |
| `BOOST_V` | 22.5 | Loop spring speed: enough only if you tuck |
| `JUMP_V` / `JUMP_G` | 7.5 / 24 | Jump height and airtime (about 0.63 s) |
| `LAUNCH_MIN` / `LAUNCH_MAX` | 7 / 22 | Kick speed range |
| `WHISKERS` | 3 | Hits before a splat |

## Last balance run

300 games between bots of skill 0.95 / 0.75 / 0.55 / 0.30: average 13.3 rounds, 9.8 pieces built. Wins 48.7% / 29.3% / 16.7% / 5.3%. 72% of rides survived. Per game: 5.7 cards drawn, 1.2 items bought, 9.2 bumps.

Ride survival by contraption size (200 rides each):

| Pieces | Skill 1.0 | Skill 0.7 | Skill 0.4 | No input | Ride length |
|---|---|---|---|---|---|
| 0 | 100% | 100% | 100% | 100% | 1.3 s |
| 3 | 100% | 92.5% | 78% | 8.5% | 6 s |
| 6 | 99.5% | 74% | 51% | 0% | 12 s |
| 9 | 99% | 66.5% | 31.5% | 0% | 18 s |
| 12 | 99% | 49% | 16.5% | 0% | 25 s |

A mouse that ignores every hazard dies on anything bigger than 3 pieces; a perfect player almost never does.

## Sounds and music

`tools/make_sfx.py` synthesizes 40 effects (boot kick, wind, chain-lift clack, boing, bonk, splat, splash, cage clang, chicken bawk, card flip, cha-ching, tape rewind, camera shutter, four mouse screams...) and three loops: carnival oom-pah for the menu, a whistled tune for the board, fast surf for the ride. Replace any file in `assets/sfx` or `assets/music` with one of the same name.

## Not in this version

- Real 3D models and skeletal animation (next: Blender)
- Online multiplayer and local hot-seat for several humans
- Rebindable controls
