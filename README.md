<<<<<<< HEAD
# Pac-Man in Java (Swing)

A 2D Pac-Man clone written in Java with AWT/Swing (`JFrame`, `JPanel`, `javax.swing.Timer`, `KeyListener`).
21 x 19 tile grid, 32 px tiles, 3 lives, 4 ghosts, score, difficulty menu and game-over/restart.

| Menu | Normal | Hell |
|---|---|---|
| ![Difficulty menu](docs/menu.png) | ![Normal mode](docs/normal.png) | ![Hell mode](docs/hell.png) |

*Frames rendered by the game's own drawing code.*

## Two difficulties

| | NORMAL | HELL |
|---|---|---|
| Ghost movement | Wander randomly, bounce off walls (the original tutorial behaviour) | Hunt Pac-Man along the **shortest path** found with Breadth-First Search |
| Ghost behaviour | All four act alike | Each has its own personality, see below |
| Speed | Same as Pac-Man | About 67 % of Pac-Man's speed |

## Credits and what is mine

The base game follows **Kenny Yip Coding's** Java Pac-Man tutorial (game loop, tile map, `Block` entity, collision).
Everything below was added on top of it:

| Addition | What it does |
|---|---|
| Restart on `SPACE` | After "Game Over", press space to start a new game |
| Difficulty menu | Start screen to pick NORMAL or HELL; `M` returns to it at any time |
| **BFS ghost AI (HELL)** | Ghosts find the shortest path through the maze to their target |
| Ghost personalities (HELL) | Red hunts, pink ambushes ahead of Pac-Man, blue flanks, orange runs home when close (modelled on the arcade game) |
| Scatter / chase phases (HELL) | A 27 s cycle: 7 s where ghosts run to their own corner, then 20 s of hunting |
| Staggered release (HELL) | Ghosts leave their start area at different times |
| No U-turns (HELL) | Ghosts cannot reverse direction unless they are in a dead end (like the arcade game) |
| Tunnel wrap | The middle-row tunnel now wraps around; before, Pac-Man could walk out of the window (applies to both modes) |
| Headless tests | `test/` checks the pathfinding, ghost movement and menu without opening a window |

The difficulty menu and the HELL-mode ghost AI were written with AI assistance (Claude) and then verified with the tests above.
NORMAL mode was compared against the original tutorial version using identical random seeds and inputs; ghost positions, score and lives matched on every tick.

## Controls

| Key | Action |
|---|---|
| `1` or `N` | Start NORMAL (on the menu) |
| `2` or `H` | Start HELL (on the menu) |
| Arrow keys | Move |
| `Space` | Retry after Game Over (same difficulty) |
| `M` | Back to the menu |

## Run

Java 8 or newer.

VS Code: open the `PacMan` folder and run `src/App.java`.

Command line (Linux / macOS):

```bash
mkdir -p bin
javac -d bin src/*.java
cp src/*.png bin/
java -cp bin App
```

Windows: use `copy src\*.png bin` instead of `cp`.

## How the HELL-mode ghost AI works

Everything is in `PacMan.java`, in the section marked `GHOST AI`.

1. **Only at tile centres.** The game moves in 8 px steps, but a ghost only chooses a direction when it sits exactly on a tile (`x % 32 == 0 && y % 32 == 0`). Between tiles it just keeps walking, so it never clips a wall.
2. **Pick a target tile.** Each ghost has its own rule (see `ghostTarget`). In scatter phase the target is the ghost's home corner.
3. **Breadth-First Search** (`bfsDirection`) explores the tile grid outward from the ghost, one step at a time, remembering the *first move* of the path to every tile. It then returns the first move toward the reachable tile closest to the target. If the target is reachable, that is the shortest path to it. If it is not (a wall, or off the board), the ghost heads for the nearest reachable tile.
4. **No U-turns.** The reverse direction is left out of the first step, unless that would leave no option.
5. **Deterministic.** Ties are always broken in the order Up, Left, Down, Right, so the same situation always gives the same move.

The maze has at most 399 tiles, so running BFS for every ghost on every tile is cheap.

## Tuning HELL mode

Constants near the top of `PacMan.java`:

| Constant | Default | Meaning |
|---|---|---|
| `ghostPauseEvery` | `3` | Ghosts rest on every Nth tick (3 = 67 % speed, 4 = 75 %, 0 = same speed as Pac-Man) |
| `SCATTER_TICKS` | `140` | Length of the scatter phase (1 tick = 50 ms) |
| `CHASE_TICKS` | `400` | Length of the chase phase |
| `releaseTick` (in `loadMap`) | `0 / 60 / 140 / 220` | When red / pink / blue / orange leave their start |

## Tests

The tests run the real game logic without opening a window.

* `test/AiTest.java`: BFS always returns a legal step (4,536 cases); following BFS reaches the target along a path as short as an independent shortest-distance calculation; a stationary Pac-Man is always caught; ghosts move exactly 0 or 8 px per tick and never overlap a wall; release times and scatter behaviour.
* `test/MenuTest.java`: the menu freezes the game, each key starts the right mode, Space keeps the difficulty, `M` returns to the menu.

```bash
mkdir -p out
javac -d out src/*.java test/*.java
cp src/*.png out/
java -Djava.awt.headless=true -cp out AiTest
java -Djava.awt.headless=true -cp out MenuTest
```

These test the game logic, not how it looks or feels; play it to judge the difficulty.

## Structure

```
src/App.java      window and entry point
src/PacMan.java   game: menu, map, entities, loop, collisions, drawing, input, ghost AI
src/*.png         sprites
test/             headless tests (AiTest, MenuTest)
docs/             screenshots
```
=======
# PacMan
PACMAN game using Java only
>>>>>>> 1fe6454dc50ac08533f666565440910ce23d48e8
