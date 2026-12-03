# Pac-Man in Java (Swing)

A 2D Pac-Man clone written in Java with AWT/Swing (`JFrame`, `JPanel`, `javax.swing.Timer`, `KeyListener`).
21 x 19 tile grid, 32 px tiles, 4 ghosts, two difficulties, score bar, saved high scores.

| Menu | Normal | Hell | Game over |
|---|---|---|---|
| ![Difficulty menu](docs/menu.png) | ![Normal mode](docs/normal.png) | ![Hell mode](docs/hell.png) | ![Game over](docs/gameover.png) |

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
| Difficulty menu | Start screen with arrow-key / Enter selection (or `1` / `2`); `M` returns to it at any time |
| **BFS ghost AI (HELL)** | Ghosts find the shortest path through the maze to their target |
| Ghost personalities (HELL) | Red hunts, pink ambushes ahead of Pac-Man, blue flanks, orange runs home when close (modelled on the arcade game) |
| Scatter / chase phases (HELL) | A 27 s cycle: 7 s where ghosts run to their own corner, then 20 s of hunting |
| Staggered release, no U-turns (HELL) | Ghosts leave their start at different times and cannot reverse (like the arcade game) |
| Score bar | Score, best score, difficulty badge and lives shown as small Pac-Mans, in their own bar above the maze |
| Outlined walls | Rounded blue outlines drawn once into an image, instead of flat blue squares |
| Chomping Pac-Man | Drawn as an animated pie shape; the mouth only moves while he moves |
| Smooth movement | The game logic still runs at 20 ticks per second, but drawing runs at about 60 fps and slides characters between ticks |
| Antialiasing, round pellets | Smooth text and shapes, round pellets |
| `READY!` pause | A short pause at the start of a game and after losing a life |
| High scores | One best score per difficulty, saved to `highscore.txt` and shown in the menu and score bar; press `R` twice on the menu to reset them |
| Tunnel wrap | The middle-row tunnel wraps around; before, Pac-Man could walk out of the window |
| Headless tests | `test/` checks pathfinding, ghost movement, menu and UI behaviour without opening a window |

The difficulty menu, the HELL-mode ghost AI and the interface polish were written with AI assistance (Claude) and then verified with the tests above.
NORMAL mode was compared against the original tutorial version using identical random seeds and inputs; ghost positions, score and lives matched on every tick.

## Controls

| Key | Action |
|---|---|
| Up / Down (or `W` / `S`) | Choose a difficulty on the menu |
| `Enter` / `Space` | Start the highlighted difficulty |
| `1` or `N` / `2` or `H` | Start NORMAL / HELL directly |
| Arrow keys | Move |
| `Space` | Retry after Game Over (same difficulty) |
| `M` | Back to the menu |
| `R`, then `R` again | On the menu: erase both best scores (any other key cancels) |

## Run

Java 8 or newer. The window is 608 x 736 px (a 64 px score bar above the 608 x 672 maze).

VS Code: open the `PacMan` folder and run `src/App.java`.

Command line (Linux / macOS):

```bash
mkdir -p bin
javac -d bin src/*.java
cp src/*.png bin/
java -cp bin App
```

Windows: use `copy src\*.png bin` instead of `cp`.

High scores are saved in `highscore.txt` in the folder you start the game from (it is in `.gitignore`).
To reset them, press `R` twice on the menu. You can also close the game and delete that file; close the game first, because it saves its scores again when it exits.

## How the HELL-mode ghost AI works

Everything is in `PacMan.java`, in the section marked `GHOST AI`.

1. **Only at tile centres.** The game moves in 8 px steps, but a ghost only chooses a direction when it sits exactly on a tile (`x % 32 == 0 && y % 32 == 0`). Between tiles it just keeps walking, so it never clips a wall.
2. **Pick a target tile.** Each ghost has its own rule (see `ghostTarget`). In scatter phase the target is the ghost's home corner.
3. **Breadth-First Search** (`bfsDirection`) explores the tile grid outward from the ghost, one step at a time, remembering the *first move* of the path to every tile. It then returns the first move toward the reachable tile closest to the target. If the target is reachable, that is the shortest path to it. If it is not (a wall, or off the board), the ghost heads for the nearest reachable tile.
4. **No U-turns.** The reverse direction is left out of the first step, unless that would leave no option.
5. **Deterministic.** Ties are always broken in the order Up, Left, Down, Right, so the same situation always gives the same move.

The maze has at most 399 tiles, so running BFS for every ghost on every tile is cheap.

## How the drawing works

* **Logic and drawing are separate.** `move()` advances the game 20 times per second and remembers each character's previous position. A second timer repaints about 60 times per second and draws every character between its previous and current position (`smooth`, `tickProgress`). The game rules, and therefore the tests, are unchanged by this. Teleports (a reset, the tunnel) are not slid.
* **Walls are one image.** `buildWallLayer` merges the wall tiles into a single shape, rounds its outside corners (shrink, then grow back with round joins), and draws it once. Each frame only blits that image.
* **Pac-Man is a shape, not a sprite.** `drawPacmanShape` draws a pie with a mouth angle that follows a 4-tick chomp cycle. The old sprites are still used for the ghosts.
* **Antialiasing** is switched on in `paintComponent`; sprites are scaled with nearest-neighbour so the pixel art stays crisp.

## Tuning

Constants near the top of `PacMan.java`:

| Constant | Default | Meaning |
|---|---|---|
| `ghostPauseEvery` | `3` | HELL: ghosts rest on every Nth tick (3 = 67 % speed, 4 = 75 %, 0 = same speed as Pac-Man) |
| `SCATTER_TICKS` / `CHASE_TICKS` | `140` / `400` | HELL: length of the scatter and chase phases (1 tick = 50 ms) |
| `releaseTick` (in `loadMap`) | `0 / 60 / 140 / 220` | HELL: when red / pink / blue / orange leave their start |
| `READY_TICKS` | `40` | Length of the READY! pause (2 s) |
| `hudHeight` | `64` | Height of the score bar (the layout is designed for 64) |

## Tests

The tests run the real game logic without opening a window. When no display is available the game does not write a high score file.

* `test/AiTest.java`: BFS always returns a legal step (4,536 cases); following BFS reaches the target along a path as short as an independent shortest-distance calculation; a stationary Pac-Man is always caught; ghosts move exactly 0 or 8 px per tick and never overlap a wall; release times and scatter behaviour.
* `test/MenuTest.java`: the menu freezes the game, arrows / Enter / number keys start the right mode, Space keeps the difficulty, `M` returns to the menu.
* `test/UiTest.java`: layout and drawing of every screen, smooth movement between ticks, the READY! pause, the chomp counter, saving and loading high scores (including a corrupt file), and resetting the best scores, and the render timer lifecycle.

```bash
mkdir -p out
javac -d out src/*.java test/*.java
cp src/*.png out/
java -Djava.awt.headless=true -cp out AiTest
java -Djava.awt.headless=true -cp out MenuTest
java -Djava.awt.headless=true -cp out UiTest
```

These test the game logic and what is drawn into an image, not how it feels in a real window; play it to judge speed and difficulty.

## Structure

```
src/App.java      window and entry point
src/PacMan.java   game: menu, map, entities, loop, collisions, drawing, input, ghost AI, high scores
src/*.png         sprites
test/             headless tests (AiTest, MenuTest, UiTest)
docs/             screenshots
```
<<<<<<< HEAD
=======
=======
# PacMan
PACMAN game using Java only
>>>>>>> a5b2d37801c9d9a44d60d4f54b596be3c0e5cc25
