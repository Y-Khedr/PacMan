import java.util.*;

public class AiTest {
    // a fresh game in HELL mode (the BFS ghosts), timer stopped so we drive the ticks ourselves
    static PacMan hell() { PacMan x = new PacMan(); x.startGame(true); x.gameLoop.stop(); return x; }

    static int fails = 0;
    static void check(boolean ok, String msg) { System.out.println((ok ? "PASS  " : "FAIL  ") + msg); if (!ok) fails++; }

    public static void main(String[] args) throws Exception {
        PacMan g = hell();

        System.out.println("=== A. BFS unit tests ===");
        check(g.bfsDirection(3, 1, 'R', 3, 17) == 'R', "open row 3: target far right, heading right -> R");
        check(g.bfsDirection(3, 17, 'L', 3, 1) == 'L', "open row 3: target far left, heading left -> L");
        check(g.bfsDirection(3, 5, 'R', 3, 1) != 'L', "target behind me: ghost may NOT turn around -> not L");
        char turn = g.bfsDirection(3, 5, 'L', 3, 1);
        check(turn == 'L', "same target, heading left -> L");
        // every answer must be a step onto a walkable tile (including weird targets)
        int[][] weird = {{2, 3}, {-5, -5}, {40, 40}, {9, 0}, {9, 18}, {7, 1}};
        boolean allWalkable = true;
        char[] dirs = {'U', 'L', 'D', 'R'}; int[] dr = {-1, 0, 1, 0}, dc = {0, -1, 0, 1};
        int checked = 0;
        for (int r = 0; r < 21; r++) for (int c = 0; c < 19; c++) {
            if (!g.isWalkable(r, c)) continue;
            for (char cur : dirs) for (int[] t : weird) {
                char d = g.bfsDirection(r, c, cur, t[0], t[1]);
                int i = "ULDR".indexOf(d);
                if (i < 0 || !g.isWalkable(r + dr[i], c + dc[i])) allWalkable = false;
                checked++;
            }
        }
        check(allWalkable, "every walkable tile x every heading x weird targets (" + checked + " cases): always a legal step");

        // following the BFS answers step by step must arrive, and the length must equal an independent shortest distance
        int[][] pairs = {{19, 1, 1, 17}, {1, 1, 19, 17}, {15, 9, 3, 9}, {9, 1, 9, 17}, {13, 4, 3, 14}, {17, 1, 1, 1}};
        boolean arrive = true, optimal = true;
        for (int[] p : pairs) {
            // independent reference: plain BFS distance, no direction rules
            int[][] dist = new int[21][19];
            for (int[] row : dist) Arrays.fill(row, -1);
            ArrayDeque<int[]> q0 = new ArrayDeque<>();
            dist[p[0]][p[1]] = 0; q0.add(new int[]{p[0], p[1]});
            while (!q0.isEmpty()) {
                int[] cu = q0.poll();
                for (int i = 0; i < 4; i++) {
                    int nr = cu[0] + dr[i], nc = cu[1] + dc[i];
                    if (g.isWalkable(nr, nc) && dist[nr][nc] < 0) { dist[nr][nc] = dist[cu[0]][cu[1]] + 1; q0.add(new int[]{nr, nc}); }
                }
            }
            int ref = dist[p[2]][p[3]];
            int bestSteps = Integer.MAX_VALUE, worstSteps = 0;
            for (char startHeading : dirs) {
                int r = p[0], c = p[1], steps = 0; char cur = startHeading;
                while ((r != p[2] || c != p[3]) && steps < 300) {
                    char d = g.bfsDirection(r, c, cur, p[2], p[3]);
                    int i = "ULDR".indexOf(d); r += dr[i]; c += dc[i]; cur = d; steps++;
                }
                if (r != p[2] || c != p[3]) arrive = false;
                bestSteps = Math.min(bestSteps, steps); worstSteps = Math.max(worstSteps, steps);
            }
            if (bestSteps != ref || worstSteps < ref) optimal = false;
            System.out.println("      (" + p[0] + "," + p[1] + ") -> (" + p[2] + "," + p[3] + "): reference shortest = " + ref
                + ", ghost used " + bestSteps + " (best heading) to " + worstSteps + " (worst heading, no U-turn allowed)");
        }
        check(arrive, "following BFS step by step always reaches the target, from every starting heading");
        check(optimal, "with a free heading the path length equals the independent shortest distance");

        System.out.println("\n=== B. Stationary Pac-Man at many tiles, real move() logic ===");
        List<int[]> tiles = new ArrayList<>();
        for (int r = 0; r < 21; r++) for (int c = 0; c < 19; c++)
            if (g.isWalkable(r, c) && Math.abs(r - 9) + Math.abs(c - 9) >= 5) tiles.add(new int[]{r, c});
        Random rnd = new Random(7);
        List<Integer> times = new ArrayList<>();
        int notCaught = 0, badStep = 0, inWall = 0, trials = 60;
        for (int t = 0; t < trials; t++) {
            PacMan p = hell();
            int[] tile = tiles.get(rnd.nextInt(tiles.size()));
            p.pacman.x = p.pacman.startx = tile[1] * 32; p.pacman.y = p.pacman.starty = tile[0] * 32;
            p.pacman.velocityX = p.pacman.velocityY = 0;
            int caught = -1;
            for (int tick = 1; tick <= 3000; tick++) {
                Map<PacMan.Block, int[]> before = new HashMap<>();
                for (PacMan.Block gh : p.ghosts) before.put(gh, new int[]{gh.x, gh.y});
                int lives = p.lives;
                p.move();
                if (p.lives < lives) { caught = tick; break; }
                for (PacMan.Block gh : p.ghosts) {
                    int[] b = before.get(gh);
                    int d = Math.abs(gh.x - b[0]) + Math.abs(gh.y - b[1]);
                    if (d != 0 && d != 8) badStep++;
                    for (PacMan.Block w : p.walls) if (p.collision(gh, w)) { inWall++; break; }
                }
            }
            if (caught < 0) notCaught++; else times.add(caught);
        }
        Collections.sort(times);
        System.out.println("      caught " + times.size() + "/" + trials + ", ticks until caught: min " + times.get(0)
            + ", median " + times.get(times.size() / 2) + ", max " + times.get(times.size() - 1));
        check(notCaught == 0, "a stationary Pac-Man is always caught (chase works)");
        check(badStep == 0, "every ghost moves exactly 0 or 8 px per tick (never glitches or jumps)");
        check(inWall == 0, "no ghost ever overlaps a wall");

        System.out.println("\n=== C. Phases and release times (Pac-Man parked at the start) ===");
        PacMan q = hell(); q.lives = 99;
        PacMan.Block red = null, orange = null;
        for (PacMan.Block gh : q.ghosts) { if (gh.type == 'r') red = gh; if (gh.type == 'o') orange = gh; }
        int ox = orange.x, oy = orange.y;
        boolean orangeWaited = true;
        for (int tick = 1; tick <= 219; tick++) { q.move(); if (q.lives < 99) break; if (orange.x != ox || orange.y != oy) orangeWaited = false; }
        check(orangeWaited, "orange stays in the house until its release tick (220)");
        q = hell(); q.lives = 99;
        for (PacMan.Block gh : q.ghosts) if (gh.type == 'r') red = gh;
        for (int tick = 1; tick <= 138; tick++) q.move();
        int rr = red.y / 32, rc = red.x / 32;
        System.out.println("      red ghost after 138 ticks (scatter phase) is at tile (" + rr + "," + rc + "), home corner is (1,17)");
        check(Math.abs(rr - 1) + Math.abs(rc - 17) <= 4, "during scatter red heads to its top-right corner");

        System.out.println("\n" + (fails == 0 ? "ALL CHECKS PASSED" : fails + " CHECK(S) FAILED"));
    }
}
