import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;

public class UiTest {
    static int fails = 0;
    static void check(boolean ok, String msg) { System.out.println((ok ? "PASS  " : "FAIL  ") + msg); if (!ok) fails++; }
    static void key(PacMan g, int code) { g.keyReleased(new KeyEvent(g, KeyEvent.KEY_RELEASED, 0, 0, code, KeyEvent.CHAR_UNDEFINED)); }
    static PacMan game(boolean hell) { PacMan g = new PacMan(); g.startGame(hell); g.gameLoop.stop(); return g; }
    static BufferedImage paint(PacMan g) {
        Dimension d = g.getPreferredSize(); g.setSize(d);
        BufferedImage img = new BufferedImage(d.width, d.height, BufferedImage.TYPE_INT_RGB);
        Graphics2D gg = img.createGraphics(); g.paint(gg); gg.dispose(); return img;
    }
    static int nonBlack(BufferedImage img) { int n = 0; for (int y = 0; y < img.getHeight(); y += 3) for (int x = 0; x < img.getWidth(); x += 3) if ((img.getRGB(x, y) & 0xFFFFFF) != 0) n++; return n; }

    public static void main(String[] args) throws Exception {
        Path tmp = Files.createTempFile("pacman-hs", ".txt"); Files.deleteIfExists(tmp);
        System.setProperty("pacman.highscore", tmp.toString());

        System.out.println("=== layout and drawing ===");
        PacMan g = new PacMan(); g.gameLoop.stop();
        check(g.getPreferredSize().width == 608 && g.getPreferredSize().height == 672 + 64, "panel is 608 x 736 (672 maze + 64 score bar)");
        BufferedImage wl = (BufferedImage) g.wallLayer;
        check(wl.getWidth() == 608 && wl.getHeight() == 672, "wall layer covers exactly the maze");
        check(((wl.getRGB(48, 48) >>> 24) == 0), "wall layer is transparent in an open corridor (tile 1,1)");
        check(((wl.getRGB(16, 16) >>> 24) != 0), "wall layer is painted on a wall tile (tile 0,0)");

        g.menuIndex = 0; check(nonBlack(paint(g)) > 500, "menu draws (NORMAL highlighted)");
        g.menuIndex = 1; check(nonBlack(paint(g)) > 500, "menu draws (HELL highlighted)");
        PacMan p = game(false); p.readyTicks = 0;
        check(nonBlack(paint(p)) > 2000, "game screen draws");
        p.readyTicks = 40; check(nonBlack(paint(p)) > 2000, "READY! screen draws");
        p.readyTicks = 0; p.lives = 99; paint(p); p.lives = -5; paint(p); p.lives = 0;
        check(true, "lives 99 and -5 do not break the score bar");
        p.gameOver = true; p.score = 90; check(nonBlack(paint(p)) > 2000, "game over screen draws");

        System.out.println("\n=== smooth movement between ticks ===");
        check(g.smooth(100, 108, 0f) == 100f && g.smooth(100, 108, 1f) == 108f && g.smooth(100, 108, 0.5f) == 104f, "slides from the old to the new position");
        check(g.smooth(100, 116, 0.5f) == 108f, "a 16 px step (turning) is still slid");
        check(g.smooth(100, 400, 0.5f) == 400f, "a teleport (reset / tunnel) is NOT slid");
        PacMan q = game(false); q.readyTicks = 0;
        check(q.tickProgress() == 1f, "progress is 1 when the loop is not running");
        q.gameLoop.start(); q.lastTickNanos = System.nanoTime() - 25_000_000L;
        float mid = q.tickProgress(); q.lastTickNanos = System.nanoTime() - 2_000_000_000L; float late = q.tickProgress(); q.gameLoop.stop();
        check(mid >= 0f && mid <= 1f && late == 1f, "progress stays between 0 and 1");

        System.out.println("\n=== READY! pause ===");
        PacMan r = new PacMan(); r.gameLoop.stop();
        key(r, KeyEvent.VK_1); r.gameLoop.stop();
        check(r.readyTicks == r.READY_TICKS, "a new game starts with the READY! pause");
        int[] before = {r.pacman.x, r.pacman.y}; StringBuilder gs = new StringBuilder(); for (PacMan.Block b : r.ghosts) gs.append(b.x).append(b.y);
        key(r, KeyEvent.VK_LEFT);
        check(r.pacman.velocityX == 0 && r.pacman.x == before[0], "steering is ignored during READY!");
        for (int i = 0; i < r.READY_TICKS; i++) r.actionPerformed(null);
        StringBuilder gs2 = new StringBuilder(); for (PacMan.Block b : r.ghosts) gs2.append(b.x).append(b.y);
        check(r.readyTicks == 0 && gs.toString().equals(gs2.toString()) && r.pacman.x == before[0], "nothing moves during the whole pause");
        key(r, KeyEvent.VK_LEFT); for (int i = 0; i < 5; i++) r.actionPerformed(null);
        check(r.pacman.x < before[0], "after the pause Pac-Man answers the arrow keys and moves");
        r.gameLoop.stop();
        r.resetPositions();
        check(r.readyTicks == r.READY_TICKS, "losing a life brings the READY! pause back");

        System.out.println("\n=== chomp animation state ===");
        PacMan c = game(false); c.readyTicks = 0; c.ghosts = new java.util.HashSet<>();
        c.move(); check(!c.pacmanMoved && c.chompTicks == 0, "standing still: no chomp");
        c.pacman.velocityX = 8; c.pacman.velocityY = 0;
        c.move(); c.move(); check(c.pacmanMoved && c.chompTicks == 2, "moving: the chomp counter advances each tick");

        System.out.println("\n=== high scores ===");
        PacMan h = game(false); h.readyTicks = 0;
        check(h.highNormal == 0 && h.highHell == 0 && h.persistHighScores, "starts at 0 with saving enabled (file path set by the test)");
        h.score = 70; h.bumpHighScore(); check(h.highNormal == 70 && h.highHell == 0, "NORMAL score only raises the NORMAL best");
        h.startGame(true); h.gameLoop.stop(); h.score = 30; h.bumpHighScore(); check(h.highHell == 30 && h.highNormal == 70, "HELL has its own best");
        h.score = 10; h.bumpHighScore(); check(h.highHell == 30, "a lower score does not lower the best");
        h.saveHighScores();
        check(Files.exists(tmp), "the high score file is written");
        PacMan h2 = new PacMan(); h2.gameLoop.stop();
        check(h2.highNormal == 70 && h2.highHell == 30, "a new session loads the saved scores");
        h2.startGame(false); h2.gameLoop.stop();
        check(h2.highAtStart == 70, "the best at the start of a game is remembered (for NEW HIGH SCORE)");

        // game over inside the timer-driven loop saves by itself
        PacMan o = game(false); o.readyTicks = 0; o.score = 500; o.bumpHighScore(); o.lives = 1;
        for (PacMan.Block b : o.ghosts) { b.x = o.pacman.x; b.y = o.pacman.y; break; }
        o.actionPerformed(null);
        PacMan o2 = new PacMan(); o2.gameLoop.stop();
        check(o.gameOver && o2.highNormal == 500, "game over saves the best score");

        System.out.println("\n=== resetting the best scores (R twice on the menu) ===");
        PacMan rs = new PacMan(); rs.gameLoop.stop();
        rs.highNormal = 70; rs.highHell = 30; rs.saveHighScores();
        key(rs, KeyEvent.VK_R);
        check(rs.inMenu && rs.confirmReset && rs.highNormal == 70 && rs.highHell == 30, "first R only asks - nothing is erased yet");
        check(nonBlack(paint(rs)) > 500, "the confirmation screen draws");
        key(rs, KeyEvent.VK_DOWN);
        check(!rs.confirmReset && rs.highNormal == 70 && rs.highHell == 30, "any other key cancels the question");
        key(rs, KeyEvent.VK_R); key(rs, KeyEvent.VK_DOWN); key(rs, KeyEvent.VK_R);
        check(rs.confirmReset && rs.highNormal == 70, "R, other key, R counts as a NEW first press (no accidental reset)");
        key(rs, KeyEvent.VK_R);
        check(rs.highNormal == 0 && rs.highHell == 0 && !rs.confirmReset && rs.inMenu, "second R erases both best scores and stays on the menu");
        PacMan rs2 = new PacMan(); rs2.gameLoop.stop();
        check(rs2.highNormal == 0 && rs2.highHell == 0, "the reset is saved: a new session starts at 0");
        key(rs, KeyEvent.VK_R); rs.startGame(false); rs.gameLoop.stop(); rs.showMenu();
        check(!rs.confirmReset, "a pending question does not survive leaving the menu");
        PacMan inGame = game(false); inGame.readyTicks = 0; inGame.highNormal = 12;
        key(inGame, KeyEvent.VK_R); key(inGame, KeyEvent.VK_R);
        check(!inGame.inMenu && inGame.highNormal == 12, "R does nothing during a game");
        PacMan sc = new PacMan(); sc.gameLoop.stop(); sc.highNormal = 5; sc.highHell = 9; sc.saveHighScores();
        key(sc, KeyEvent.VK_R); key(sc, KeyEvent.VK_R);
        sc.startGame(false); sc.gameLoop.stop(); sc.readyTicks = 0; sc.score = 20; sc.bumpHighScore();
        check(sc.highNormal == 20 && sc.highHell == 0, "after a reset new scores count from 0 again");

        Files.write(tmp, "garbage\nnormal=abc\n=\n".getBytes());
        PacMan bad = new PacMan(); bad.gameLoop.stop();
        check(bad.highNormal == 0 && bad.highHell == 0, "a corrupt file is ignored instead of crashing");

        System.setProperty("pacman.highscore", "none");
        Files.deleteIfExists(tmp);
        PacMan none = game(false); none.score = 99; none.bumpHighScore(); none.saveHighScores();
        check(!Files.exists(tmp) && !none.persistHighScores, "\"none\" turns saving off (used for test runs)");
        Files.deleteIfExists(tmp);

        System.out.println("\n=== render loop lifecycle ===");
        try {
            PacMan w = new PacMan(); w.gameLoop.stop();
            check(!w.renderLoop.isRunning(), "the 60 fps timer is off until the panel is on screen");
            w.addNotify(); boolean on = w.renderLoop.isRunning(); w.removeNotify();
            check(on && !w.renderLoop.isRunning(), "addNotify starts it and removeNotify stops it");
        } catch (Throwable t) {
            System.out.println("SKIP  render loop lifecycle (cannot create a peer here): " + t);
        }

        System.out.println("\n" + (fails == 0 ? "ALL UI CHECKS PASSED" : fails + " CHECK(S) FAILED"));
        System.out.flush();
        Runtime.getRuntime().halt(fails == 0 ? 0 : 1);   // halt, not exit: skips the games' shutdown hooks so no temp file is rewritten
    }
}
