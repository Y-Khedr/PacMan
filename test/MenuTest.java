import java.awt.event.KeyEvent;

public class MenuTest {
    static int fails = 0;
    static void check(boolean ok, String msg) { System.out.println((ok ? "PASS  " : "FAIL  ") + msg); if (!ok) fails++; }
    static void key(PacMan g, int code) { g.keyReleased(new KeyEvent(g, KeyEvent.KEY_RELEASED, 0, 0, code, KeyEvent.CHAR_UNDEFINED)); }
    static void ticks(PacMan g, int n) { for (int i = 0; i < n; i++) g.actionPerformed(null); }
    static String ghostsSnap(PacMan g) { StringBuilder sb = new StringBuilder(); for (PacMan.Block b : g.ghosts) sb.append(b.x).append(',').append(b.y).append(' '); return sb.toString(); }

    public static void main(String[] args) {
        PacMan g = new PacMan();
        g.gameLoop.stop();

        check(g.inMenu, "game opens on the menu");
        String before = ghostsSnap(g); int px = g.pacman.x, py = g.pacman.y; char pdir = g.pacman.direction;
        ticks(g, 200);
        check(before.equals(ghostsSnap(g)) && px == g.pacman.x && py == g.pacman.y, "nothing moves while the menu is showing (200 ticks)");
        key(g, KeyEvent.VK_M);
        check(g.inMenu, "M does nothing on the menu");
        int idx = g.menuIndex; key(g, KeyEvent.VK_DOWN);
        check(g.inMenu && g.menuIndex != idx && g.pacman.direction == pdir, "arrow keys only move the menu highlight");
        key(g, KeyEvent.VK_UP);
        check(g.inMenu && g.menuIndex == idx, "UP moves the highlight back");
        key(g, KeyEvent.VK_DOWN); key(g, KeyEvent.VK_ENTER);
        check(!g.inMenu && g.hellMode, "DOWN then ENTER starts HELL");
        key(g, KeyEvent.VK_M); key(g, KeyEvent.VK_UP); key(g, KeyEvent.VK_SPACE);
        check(!g.inMenu && !g.hellMode, "UP then SPACE starts NORMAL");
        key(g, KeyEvent.VK_M);

        key(g, KeyEvent.VK_1);
        check(!g.inMenu && !g.hellMode, "key 1 starts NORMAL");
        g.gameLoop.stop();
        ticks(g, g.READY_TICKS + 40);   // the READY! pause first, then play
        check(!ghostsSnap(g).equals(before), "ghosts move in NORMAL");

        key(g, KeyEvent.VK_M);
        check(g.inMenu, "M returns to the menu during a game");
        key(g, KeyEvent.VK_2);
        check(!g.inMenu && g.hellMode, "key 2 starts HELL");
        check(g.lives == 3 && g.score == 0 && !g.gameOver, "a new game starts with 3 lives, score 0");
        g.gameLoop.stop();

        // game over -> SPACE retries in the SAME mode, M goes to the menu
        g.lives = 0; g.gameOver = true; g.score = 120;
        key(g, KeyEvent.VK_SPACE);
        check(!g.gameOver && g.lives == 3 && g.score == 0 && g.hellMode, "SPACE after game over restarts and keeps HELL");
        g.gameLoop.stop();
        g.gameOver = true;
        key(g, KeyEvent.VK_M);
        check(g.inMenu, "M after game over opens the menu");
        key(g, KeyEvent.VK_N);
        check(!g.inMenu && !g.hellMode && !g.gameOver, "key N starts NORMAL (and clears game over)");
        key(g, KeyEvent.VK_M); key(g, KeyEvent.VK_H);
        check(!g.inMenu && g.hellMode, "key H starts HELL");
        key(g, KeyEvent.VK_M); key(g, KeyEvent.VK_NUMPAD1);
        check(!g.inMenu && !g.hellMode, "numpad 1 starts NORMAL");
        key(g, KeyEvent.VK_M); key(g, KeyEvent.VK_NUMPAD2);
        check(!g.inMenu && g.hellMode, "numpad 2 starts HELL");

        // arrow keys still steer Pac-Man in a running game
        g.gameLoop.stop();
        g.readyTicks = 0;               // steering is ignored during the READY! pause
        key(g, KeyEvent.VK_LEFT);
        check(g.pacman.direction == 'L', "arrow keys still steer Pac-Man in a game");

        // a real life lost inside HELL keeps HELL and resets the ghost release timers
        g.ticks = 500; g.resetPositions();
        check(g.hellMode && g.ticks == 0, "losing a life keeps the mode and restarts the release timers");

        g.gameLoop.stop();
        System.out.println("\n" + (fails == 0 ? "ALL MENU CHECKS PASSED" : fails + " CHECK(S) FAILED"));
    }
}
