import java.awt.*;
import javax.swing.*;
import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import java.awt.event.KeyListener;
import java.awt.event.KeyEvent;
import java.awt.geom.Area;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Random;

//an inheretince with JPanel
//implementing Action and Key listener
public class PacMan extends JPanel implements ActionListener, KeyListener{
    class Block{
        int x;
        int y;
        int width;
        int height;
        Image image;

        //starting postion
        int starty;
        int startx;

        //Movement
        char direction = 'U'; //U D L R
        int velocityX = 0;
        int velocityY = 0;

        //ghost AI: which ghost this is ('r','p','b','o') and the tick when it leaves its start spot
        char type = ' ';
        int releaseTick = 0;

        //where the block was one tick ago (only used to draw smooth movement between two ticks)
        int prevX;
        int prevY;

        //constructor for Block
        Block(Image image, int x, int y, int width, int height){
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.image = image;
            this.startx = x;
            this.starty = y;
            this.prevX = x;
            this.prevY = y;
        }

        void updateDirection(char direction){
            char prevDirection = this.direction;
            this.direction = direction;
            updateVelocity();
            this.x += this.velocityX;
            this.y += this.velocityY;
            for(Block wall: walls){
                if(collision(this, wall)){
                    this.x -= this.velocityX;
                    this.y -= this.velocityY;
                    this.direction = prevDirection;
                    updateVelocity();
                }
            }
        }

        void updateVelocity(){
            if(this.direction == 'U'){ //UP is negative
                this.velocityX = 0;
                this.velocityY = -tileSize/4;
            }
            else if(this.direction == 'D'){ //Down is Positive
                this.velocityX = 0;
                this.velocityY = tileSize/4;
            }
            else if(this.direction == 'L'){ //Left is negative
                this.velocityX = -tileSize/4;
                this.velocityY = 0;
            }
            else if(this.direction == 'R'){ //Right is Positive
                this.velocityX = tileSize/4;
                this.velocityY = 0;
            }
        }

        //reset movement
        void reset(){
            this.x = this.startx;
            this.y = this.starty;
            this.prevX = this.startx;
            this.prevY = this.starty;
        }
    }

    //same size as window
    //make it private(inaccesible to any outside user)
    private int rowCount = 21;
    private int columnCount = 19;
    private int tileSize = 32; // Size of each tile in pixels
    private int boardWidth = columnCount * tileSize;
    private int boardHeight = rowCount * tileSize;

    //images for ghost + wall
    private Image wallImage;
    private Image blueGhostImage;
    private Image orangeGhostImage;
    private Image pinkGhostImage;
    private Image redGhostImage;

    //images for pacman
    private Image pacmanUpImage;
    private Image pacmanDownImage;
    private Image pacmanLeftImage;
    private Image pacmanRightImage;

    //Tile Map
    //X = wall, O = skip, P = pac man, ' ' = food
    //Ghosts: b = blue, o = orange, p = pink, r = red
    private String[] tileMap = {
        "XXXXXXXXXXXXXXXXXXX",
        "X        X        X",
        "X XX XXX X XXX XX X",
        "X                 X",
        "X XX X XXXXX X XX X",
        "X    X       X    X",
        "XXXX XXXX XXXX XXXX",
        "OOOX X       X XOOO",
        "XXXX X XXrXX X XXXX",
        "O       bpo       O",
        "XXXX X XXXXX X XXXX",
        "OOOX X       X XOOO",
        "XXXX X XXXXX X XXXX",
        "X        X        X",
        "X XX XXX X XXX XX X",
        "X  X     P     X  X",
        "XX X X XXXXX X X XX",
        "X    X   X   X    X",
        "X XXXXXX X XXXXXX X",
        "X                 X",
        "XXXXXXXXXXXXXXXXXXX" 
    };

    //HashSet for the movement and the background
    HashSet<Block> walls;
    HashSet<Block> foods;
    HashSet<Block> ghosts;
    Block pacman;

    Timer gameLoop;
    //the Directions for the move function + the random for ghosts
    char[] directions = {'U', 'D', 'L', 'R'};
    Random random = new Random();

    //game stats
    int score = 0; //increase through food
    int lives = 3;
    boolean gameOver = false;

    //menu + difficulty: NORMAL = random ghosts (the original tutorial behaviour), HELL = BFS ghosts that hunt you
    boolean inMenu = true;
    boolean hellMode = false;

    //UI state
    final int hudHeight = 64;                 //score bar above the maze
    int menuIndex = 0;                        //highlighted menu entry: 0 = NORMAL, 1 = HELL
    boolean confirmReset = false;             //true after the first R on the menu: a second R erases the best scores
    int readyTicks = 0;                       //"READY!" pause before play starts (1 tick = 50ms)
    final int READY_TICKS = 40;               //2 seconds
    int chompTicks = 0;                       //drives pacman's mouth animation
    boolean pacmanMoved = false;              //did pacman move during the last tick?
    long lastTickNanos = System.nanoTime();   //used to smooth movement between two game ticks
    Timer renderLoop;                         //redraws ~60 times per second (the game logic still runs 20 ticks per second)
    Image wallLayer;                          //the maze walls, drawn once into an image

    //colours
    final Color WALL_BLUE = new Color(33, 33, 222);
    final Color WALL_FILL = new Color(8, 8, 40);
    final Color PAC_YELLOW = new Color(255, 221, 0);
    final Color PELLET = new Color(255, 228, 196);

    //high scores (one per difficulty), kept in a small text file next to where the game is started
    int highNormal = 0;
    int highHell = 0;
    int highAtStart = 0;                      //best score when the current game began (to show NEW HIGH SCORE)
    boolean persistHighScores = true;
    String highScorePath = "highscore.txt";

    //ghost AI settings (1 tick = 50ms)
    int ticks = 0;                       //counts game ticks since the last reset
    final int SCATTER_TICKS = 140;       //7 seconds: ghosts run to their own corner
    final int CHASE_TICKS = 400;         //20 seconds: ghosts hunt pacman
    int ghostPauseEvery = 3;             //ghosts rest on every 3rd tick = 67% of pacman's speed (4 = 75%, 0 = same speed as pacman)
    final char[] ghostDirs = {'U', 'L', 'D', 'R'}; //fixed order so ties are always broken the same way
    final int[] dirRow = {-1, 0, 1, 0};
    final int[] dirCol = {0, -1, 0, 1};

    //constructor for the class
    PacMan(){
        setPreferredSize(new Dimension(boardWidth, boardHeight + hudHeight));
        setBackground(Color.BLACK);
        
        addKeyListener(this);
        setFocusable(true);

        //loading (ghost + wall) images
        wallImage = new ImageIcon(getClass().getResource("./wall.png")).getImage();
        blueGhostImage = new ImageIcon(getClass().getResource("./blueGhost.png")).getImage();
        orangeGhostImage = new ImageIcon(getClass().getResource("./orangeGhost.png")).getImage();
        pinkGhostImage = new ImageIcon(getClass().getResource("./pinkGhost.png")).getImage();
        redGhostImage = new ImageIcon(getClass().getResource("./redGhost.png")).getImage();

        //loading pacman images
        pacmanUpImage = new ImageIcon(getClass().getResource("./pacmanUp.png")).getImage();
        pacmanDownImage = new ImageIcon(getClass().getResource("./pacmanDown.png")).getImage();
        pacmanLeftImage = new ImageIcon(getClass().getResource("./pacmanLeft.png")).getImage();
        pacmanRightImage = new ImageIcon(getClass().getResource("./pacmanRight.png")).getImage();

        loadMap();
        wallLayer = buildWallLayer();
        loadHighScores();

        //ever 50 mil sec, we will call rhe action performed function
        //(the game logic runs at 20 ticks per second)
        gameLoop = new Timer(50, this); 
        gameLoop.start();

        //drawing runs separately at ~60 fps and slides things smoothly between two ticks
        renderLoop = new Timer(16, e -> repaint()); //started in addNotify, i.e. only when the window exists


    }
    public void loadMap(){
        walls = new HashSet<Block>();
        foods = new HashSet<Block>();
        ghosts = new HashSet<Block>();
        
        for(int r=0; r < rowCount; r++){
            for(int c=0; c < columnCount; c++){
                //using the array of Strings that covers the entire map
                String row = tileMap[r];
                char tileMapChar = row.charAt(c);

                int x = c * tileSize;
                int y = r * tileSize;
                
                //diff scenarios based on diff chars(X, ' ', O, p, r, o, b, P)
                if(tileMapChar == 'X'){
                    Block wall = new Block(wallImage, x, y, tileSize, tileSize);
                    walls.add(wall);
                }
                //ghosts
                else if(tileMapChar == 'b'){ //blue ghost
                    Block ghost = new Block(blueGhostImage, x, y, tileSize, tileSize);
                    ghost.type = 'b';
                    ghost.releaseTick = 140;
                    ghosts.add(ghost);
                }
                else if(tileMapChar == 'o'){ //orange ghost
                    Block ghost = new Block(orangeGhostImage, x, y, tileSize, tileSize);
                    ghost.type = 'o';
                    ghost.releaseTick = 220;
                    ghosts.add(ghost);
                }
                else if(tileMapChar == 'p'){ //pink ghost
                    Block ghost = new Block(pinkGhostImage, x, y, tileSize, tileSize);
                    ghost.type = 'p';
                    ghost.releaseTick = 60;
                    ghosts.add(ghost);
                }
                else if(tileMapChar == 'r'){ //red ghost
                    Block ghost = new Block(redGhostImage, x, y, tileSize, tileSize);
                    ghost.type = 'r';
                    ghost.releaseTick = 0;
                    ghosts.add(ghost);
                }
                //pacman
                else if(tileMapChar == 'P'){
                    pacman = new Block(pacmanRightImage, x, y, tileSize, tileSize);
                }
                //food = whiteSpace
                else if(tileMapChar == ' '){
                    Block food = new Block(null, x + 14, y + 14, 4, 4);
                    foods.add(food);
                }

            }
        }

    }
    @Override
    public void addNotify(){
        super.addNotify();
        renderLoop.start(); //smooth redraws only while the panel is really on screen
    }

    @Override
    public void removeNotify(){
        renderLoop.stop();
        super.removeNotify();
    }

    Font font(int style, int size){
        return new Font("Arial", style, size);
    }

    public void paintComponent(Graphics g){
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        //antialiasing for shapes and text, crisp (nearest neighbour) scaling for the pixel-art sprites
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        draw(g2);
        g2.dispose();
    }

    public void draw(Graphics g){
        Graphics2D g2 = (Graphics2D) g;
        if(inMenu){
            drawMenu(g2);
            return;
        }
        drawHud(g2);

        g2.translate(0, hudHeight); //everything below is drawn in maze coordinates, under the score bar
        float a = tickProgress();

        g2.drawImage(wallLayer, 0, 0, null);

        g2.setColor(PELLET);
        for(Block food: foods)
            g2.fillOval(food.x - 1, food.y - 1, food.width + 2, food.height + 2);

        for(Block ghost: ghosts){
            int gx = Math.round(smooth(ghost.prevX, ghost.x, a));
            int gy = Math.round(smooth(ghost.prevY, ghost.y, a));
            g2.drawImage(ghost.image, gx, gy, ghost.width, ghost.height, null);
        }

        drawPacman(g2, a);

        if(readyTicks > 0 && !gameOver){
            g2.setColor(Color.BLACK);
            g2.fillRect(boardWidth / 2 - 56, tileSize * 11 + 3, 112, 26); //hides the pellets behind the text
            g2.setColor(PAC_YELLOW);
            g2.setFont(font(Font.BOLD, 24));
            centerText(g2, "READY!", tileSize * 11 + 25);
        }
        if(gameOver){
            drawGameOver(g2);
        }
        g2.translate(0, -hudHeight);
    }

    //how far we are between the last tick (0) and the next one (1)
    float tickProgress(){
        if(inMenu || gameOver || readyTicks > 0 || !gameLoop.isRunning()){
            return 1f;
        }
        float a = (System.nanoTime() - lastTickNanos) / 50_000_000f;
        return Math.max(0f, Math.min(1f, a));
    }

    //a position between "from" (one tick ago) and "to" (now). Teleports (a reset, the tunnel) are not slid.
    float smooth(int from, int to, float a){
        if(Math.abs(to - from) > tileSize / 2){
            return to;
        }
        return from + (to - from) * a;
    }

    //pacman is drawn as a chomping pie shape (so the mouth can animate) instead of four fixed sprites
    void drawPacman(Graphics2D g, float a){
        //the sprite that keyReleased picked still tells us which way he faces
        char facing = pacman.image == pacmanUpImage ? 'U'
                    : pacman.image == pacmanDownImage ? 'D'
                    : pacman.image == pacmanLeftImage ? 'L' : 'R';
        double open = 0.6; //standing still: mouth half open
        if(pacmanMoved){
            double phase = (chompTicks + a) % 4; //one chomp = 4 ticks = 200 ms
            open = phase < 2 ? phase / 2 : (4 - phase) / 2; //closed -> open -> closed
        }
        int px = Math.round(smooth(pacman.prevX, pacman.x, a));
        int py = Math.round(smooth(pacman.prevY, pacman.y, a));
        drawPacmanShape(g, px, py, pacman.width, facing, open);
    }

    //a yellow pie with a mouth. open: 0 = almost closed, 1 = wide open
    void drawPacmanShape(Graphics2D g, int x, int y, int size, char facing, double open){
        int half = (int) Math.round(2 + 43 * open); //half the mouth angle, in degrees
        int centre = facing == 'R' ? 0 : facing == 'U' ? 90 : facing == 'L' ? 180 : 270;
        g.setColor(PAC_YELLOW);
        g.fillArc(x + 1, y + 1, size - 2, size - 2, centre + half, 360 - 2 * half);
    }

    //the score bar above the maze
    void drawHud(Graphics2D g){
        g.setColor(new Color(8, 8, 20));
        g.fillRect(0, 0, boardWidth, hudHeight);
        g.setColor(WALL_BLUE);
        g.fillRect(0, hudHeight - 3, boardWidth, 3);

        //score
        g.setFont(font(Font.BOLD, 12));
        g.setColor(Color.GRAY);
        g.drawString("SCORE", 20, 22);
        g.setFont(font(Font.BOLD, 26));
        g.setColor(Color.WHITE);
        g.drawString(String.valueOf(score), 20, 52);

        //best score of the current difficulty
        g.setFont(font(Font.BOLD, 12));
        g.setColor(Color.GRAY);
        g.drawString("BEST", 190, 22);
        g.setFont(font(Font.BOLD, 26));
        g.setColor(PAC_YELLOW);
        g.drawString(String.valueOf(currentHigh()), 190, 52);

        //difficulty badge (top right)
        String label = hellMode ? "HELL" : "NORMAL";
        int badgeW = 88, badgeH = 22;
        int badgeX = boardWidth - 20 - badgeW, badgeY = 8;
        g.setColor(hellMode ? new Color(190, 25, 25) : new Color(70, 70, 110));
        g.fillRoundRect(badgeX, badgeY, badgeW, badgeH, 22, 22);
        g.setFont(font(Font.BOLD, 13));
        g.setColor(Color.WHITE);
        g.drawString(label, badgeX + (badgeW - g.getFontMetrics().stringWidth(label)) / 2, badgeY + 16);

        //lives as small pacmans (bottom right)
        int shown = Math.max(0, Math.min(lives, 6));
        for(int i = 0; i < shown; i++){
            drawPacmanShape(g, boardWidth - 20 - 22 - i * 28, 34, 22, 'R', 0.7);
        }
    }

    void drawGameOver(Graphics2D g){
        int w = 380, h = 190;
        int x = (boardWidth - w) / 2, y = (boardHeight - h) / 2;
        g.setColor(new Color(0, 0, 0, 215));
        g.fillRoundRect(x, y, w, h, 28, 28);
        g.setColor(hellMode ? new Color(190, 25, 25) : WALL_BLUE);
        g.setStroke(new BasicStroke(3f));
        g.drawRoundRect(x, y, w, h, 28, 28);

        g.setColor(new Color(235, 50, 50));
        g.setFont(font(Font.BOLD, 40));
        centerText(g, "GAME OVER", y + 55);

        g.setColor(Color.WHITE);
        g.setFont(font(Font.BOLD, 22));
        centerText(g, "SCORE  " + score, y + 92);

        boolean newBest = score > 0 && score > highAtStart;
        g.setFont(font(Font.BOLD, 17));
        g.setColor(newBest ? PAC_YELLOW : Color.GRAY);
        centerText(g, newBest ? "NEW HIGH SCORE!" : "BEST  " + currentHigh(), y + 122);

        g.setColor(Color.LIGHT_GRAY);
        g.setFont(font(Font.PLAIN, 15));
        centerText(g, "SPACE: retry        M: menu", y + 158);
    }

    //the maze walls as ONE image, built once: dark shapes with a rounded blue outline
    Image buildWallLayer(){
        Area mass = new Area();
        for(int r = 0; r < rowCount; r++){
            int c = 0;
            while(c < columnCount){
                if(tileMap[r].charAt(c) == 'X'){
                    int runStart = c;
                    while(c < columnCount && tileMap[r].charAt(c) == 'X') c++;
                    //one rectangle for a whole run of walls in this row (much faster than one per tile)
                    mass.add(new Area(new Rectangle(runStart * tileSize, r * tileSize, (c - runStart) * tileSize, tileSize)));
                }
                else{
                    c++;
                }
            }
        }
        //round the outside corners: shrink the shape, then grow it back with round joins
        float radius = 7f;
        Area shrunk = new Area(mass);
        shrunk.subtract(new Area(new BasicStroke(radius * 2).createStrokedShape(mass)));
        Area rounded = new Area(shrunk);
        rounded.add(new Area(new BasicStroke(radius * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(shrunk)));

        BufferedImage img = new BufferedImage(boardWidth, boardHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(WALL_FILL);
        g.fill(rounded);
        g.setColor(WALL_BLUE);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(rounded);
        g.dispose();
        return img;
    }

    // ---------------------------------------------------------------- high scores
    void loadHighScores(){
        String path = System.getProperty("pacman.highscore"); //tests can point this elsewhere, or use "none"
        if(path != null){
            persistHighScores = !path.equals("none");
            if(persistHighScores) highScorePath = path;
        }
        else{
            persistHighScores = !GraphicsEnvironment.isHeadless(); //no files from window-less test runs
        }
        if(!persistHighScores) return;
        try{
            for(String line : java.nio.file.Files.readAllLines(java.nio.file.Paths.get(highScorePath))){
                String[] kv = line.split("=");
                if(kv.length != 2) continue;
                int value = Math.max(0, Integer.parseInt(kv[1].trim()));
                if(kv[0].trim().equals("normal")) highNormal = value;
                else if(kv[0].trim().equals("hell")) highHell = value;
            }
        }
        catch(Exception ex){
            //no file yet (or it is unreadable): start from 0
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> saveHighScores())); //also save when the window is closed
    }

    void saveHighScores(){
        if(!persistHighScores) return;
        try{
            String text = "normal=" + highNormal + "\nhell=" + highHell + "\n";
            java.nio.file.Files.write(java.nio.file.Paths.get(highScorePath), text.getBytes());
        }
        catch(Exception ex){
            //could not write (read-only folder?): the game still works, the score just is not kept
        }
    }

    //erase both best scores (and the saved file content) - used by pressing R twice on the menu
    void resetHighScores(){
        highNormal = 0;
        highHell = 0;
        highAtStart = 0;
        saveHighScores();
    }

    int currentHigh(){
        return hellMode ? highHell : highNormal;
    }

    void bumpHighScore(){
        if(hellMode){
            if(score > highHell) highHell = score;
        }
        else if(score > highNormal){
            highNormal = score;
        }
    }

    public void move(){
        ticks++;
        pacman.prevX = pacman.x;
        pacman.prevY = pacman.y;
        for(Block ghost:ghosts){
            ghost.prevX = ghost.x;
            ghost.prevY = ghost.y;
        }
        pacman.x += pacman.velocityX;
        pacman.y += pacman.velocityY;

        //checking wall collisions
        for(Block wall: walls){
            if(collision(pacman, wall)){
                pacman.x -= pacman.velocityX;
                pacman.y -= pacman.velocityY;
                break;
            }
        }

        //tunnel wrap: leaving the board on one side of the middle row brings pacman back on the other side
        if(pacman.x + pacman.width <= 0) pacman.x = boardWidth;
        else if(pacman.x >= boardWidth) pacman.x = -pacman.width;

        pacmanMoved = pacman.x != pacman.prevX || pacman.y != pacman.prevY;
        if(pacmanMoved) chompTicks++; //drives the mouth animation

        //checking ghost collisions
        for(Block ghost:ghosts){
            if(collision(ghost, pacman)){
                lives-=1;
                if(lives == 0){
                    gameOver = true;
                    return;
                }
                resetPositions();
            }

            if(hellMode){
                //HELL: wait inside until released, then at the centre of every tile pick the next direction with BFS
                if(ticks < ghost.releaseTick){
                    continue;
                }
                if(ghostPauseEvery > 0 && ticks % ghostPauseEvery == 0){
                    continue; //ghosts are slower than pacman, so he can outrun them in a straight line
                }
                if(ghost.x % tileSize == 0 && ghost.y % tileSize == 0){
                    steerGhost(ghost);
                }
            }
            else if(ghost.y == tileSize*9 && ghost.direction != 'U' && ghost.direction!='D'){
                //NORMAL: the original tutorial rule, random ghosts get pushed up out of their start row
                ghost.updateDirection('U');
            }

            ghost.x += ghost.velocityX;
            ghost.y += ghost.velocityY;

            for(Block wall: walls){
                if(collision(ghost, wall) || ghost.x <= 0 || ghost.x + ghost.width >= boardWidth){
                    ghost.x -= ghost.velocityX;
                    ghost.y -= ghost.velocityY;
                    char newDirection = directions[random.nextInt(4)];
                    ghost.updateDirection(newDirection);
                }
            }
        }

        //checking food collision
        Block foodEaten = null;
        for(Block food:foods){
            if(collision(pacman, food)){
                foodEaten = food;
                score += 10;
            }
        }
        foods.remove(foodEaten);
        bumpHighScore();
        if(foods.isEmpty()){
            loadMap();
            resetPositions();
        }
    }

    public boolean collision(Block a, Block b){
        return a.x < b.x + b.width &&
               a.x + a.width > b.x &&
               a.y < b.y + b.height &&
               a.y + a.height > b.y;
    }

    // =====================================================================
    //                    GHOST AI  (BFS path finding)
    // =====================================================================

    //can a ghost stand on this tile? walls ('X') and skip tiles ('O') cannot be entered
    boolean isWalkable(int r, int c){
        if(r < 0 || r >= rowCount || c < 0 || c >= columnCount) return false; //bounds first, so charAt never fails
        char t = tileMap[r].charAt(c);
        return t != 'X' && t != 'O';
    }

    char opposite(char d){
        if(d == 'U') return 'D';
        if(d == 'D') return 'U';
        if(d == 'L') return 'R';
        return 'L';
    }

    int dirIndex(char d){
        for(int i = 0; i < 4; i++) if(ghostDirs[i] == d) return i;
        return 0;
    }

    //first SCATTER_TICKS of every cycle = scatter, the rest = chase
    boolean inScatterPhase(){
        return ticks % (SCATTER_TICKS + CHASE_TICKS) < SCATTER_TICKS;
    }

    //each ghost has its own home corner (row, column)
    int[] scatterCorner(char type){
        if(type == 'r') return new int[]{1, columnCount - 2};            //red: top right
        if(type == 'p') return new int[]{1, 1};                          //pink: top left
        if(type == 'b') return new int[]{rowCount - 2, columnCount - 2}; //blue: bottom right
        return new int[]{rowCount - 2, 1};                               //orange: bottom left
    }

    //which tile is this ghost trying to reach right now? (like the original arcade game)
    int[] ghostTarget(Block ghost, int row, int col){
        if(inScatterPhase()) return scatterCorner(ghost.type);

        //pacman's tile, taken from the centre of his body (floorDiv also works for negative pixels)
        int pr = Math.floorDiv(pacman.y + tileSize / 2, tileSize);
        int pc = Math.floorDiv(pacman.x + tileSize / 2, tileSize);
        int dr = 0, dc = 0; //the way pacman is facing
        if(pacman.direction == 'U') dr = -1;
        else if(pacman.direction == 'D') dr = 1;
        else if(pacman.direction == 'L') dc = -1;
        else dc = 1;

        if(ghost.type == 'p'){ //pink ambushes: aims 4 tiles in front of pacman
            return new int[]{pr + 4 * dr, pc + 4 * dc};
        }
        if(ghost.type == 'b'){ //blue flanks: mirrors red's position around a point 2 tiles in front of pacman
            int pivotR = pr + 2 * dr, pivotC = pc + 2 * dc;
            int redR = pivotR, redC = pivotC;
            for(Block g : ghosts){
                if(g.type == 'r'){
                    redR = Math.floorDiv(g.y, tileSize);
                    redC = Math.floorDiv(g.x, tileSize);
                }
            }
            return new int[]{2 * pivotR - redR, 2 * pivotC - redC};
        }
        if(ghost.type == 'o'){ //orange is shy: chases when far away, runs home when close
            double distance = Math.hypot(pr - row, pc - col);
            return distance > 8 ? new int[]{pr, pc} : scatterCorner('o');
        }
        return new int[]{pr, pc}; //red hunts pacman directly
    }

    //decide the ghost's next direction (called only when the ghost sits exactly on a tile)
    void steerGhost(Block ghost){
        int row = ghost.y / tileSize;
        int col = ghost.x / tileSize;
        if(row < 0 || row >= rowCount || col < 0 || col >= columnCount) return;
        int[] target = ghostTarget(ghost, row, col);
        ghost.direction = bfsDirection(row, col, ghost.direction, target[0], target[1]);
        ghost.updateVelocity();
    }

    //Breadth-First Search over the tile grid.
    //Explores outward from the ghost one step at a time, remembers the FIRST move of the path to every tile,
    //then returns the first move toward the reachable tile that is closest to the target.
    //(If the target tile itself is reachable, that is simply the shortest path to it.)
    char bfsDirection(int startRow, int startCol, char currentDir, int targetRow, int targetCol){
        boolean[][] visited = new boolean[rowCount][columnCount];
        char[][] firstMove = new char[rowCount][columnCount];
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        visited[startRow][startCol] = true;

        //seed the queue with the first step. Ghosts may not turn around (like the real game),
        //unless they are in a dead end, so pass 0 skips the reverse direction and pass 1 allows it.
        char back = opposite(currentDir);
        for(int pass = 0; pass < 2 && queue.isEmpty(); pass++){
            for(int i = 0; i < 4; i++){
                if(pass == 0 && ghostDirs[i] == back) continue;
                int nr = startRow + dirRow[i], nc = startCol + dirCol[i];
                if(isWalkable(nr, nc) && !visited[nr][nc]){
                    visited[nr][nc] = true;
                    firstMove[nr][nc] = ghostDirs[i];
                    queue.add(new int[]{nr, nc});
                }
            }
        }

        int bestDist = Math.abs(startRow - targetRow) + Math.abs(startCol - targetCol);
        char bestMove = 0; //0 means "nothing is closer than where I already am"
        while(!queue.isEmpty()){
            int[] cur = queue.poll(); //oldest tile first = the BFS "ripple"
            int r = cur[0], c = cur[1];
            int dist = Math.abs(r - targetRow) + Math.abs(c - targetCol);
            if(dist < bestDist){ //BFS visits nearer tiles first, so ties keep the shorter path
                bestDist = dist;
                bestMove = firstMove[r][c];
            }
            for(int i = 0; i < 4; i++){
                int nr = r + dirRow[i], nc = c + dirCol[i];
                if(isWalkable(nr, nc) && !visited[nr][nc]){
                    visited[nr][nc] = true;
                    firstMove[nr][nc] = firstMove[r][c]; //same first move as the tile we came from
                    queue.add(new int[]{nr, nc});
                }
            }
        }
        return bestMove != 0 ? bestMove : fallbackDirection(startRow, startCol, currentDir);
    }

    //used when no tile is closer to the target: keep going straight, else turn, else turn around
    char fallbackDirection(int row, int col, char currentDir){
        char back = opposite(currentDir);
        int cur = dirIndex(currentDir);
        if(isWalkable(row + dirRow[cur], col + dirCol[cur])) return currentDir;
        for(int i = 0; i < 4; i++){
            if(ghostDirs[i] != back && isWalkable(row + dirRow[i], col + dirCol[i])) return ghostDirs[i];
        }
        return back;
    }

    //for reseting positions
    public void resetPositions(){
        pacman.reset();
        pacman.velocityX = 0;
        pacman.velocityY = 0;
        for(Block ghost:ghosts){
            ghost.reset();
            if(hellMode){
                ghost.direction = 'U';
                ghost.velocityX = 0;
                ghost.velocityY = 0;
            }
            else{
                char newDirection = directions[random.nextInt(4)];
                ghost.updateDirection(newDirection);
            }
        }
        pacman.prevX = pacman.x;
        pacman.prevY = pacman.y;
        for(Block ghost:ghosts){
            ghost.prevX = ghost.x;
            ghost.prevY = ghost.y;
        }
        pacmanMoved = false;
        readyTicks = READY_TICKS; //"READY!" pause (only the timer-driven game loop waits, move() itself does not)
        ticks = 0; //release timers start again (HELL only)
    }

    //start a fresh game in the chosen difficulty
    public void startGame(boolean hell){
        hellMode = hell;
        loadMap();
        lives = 3;
        score = 0;
        gameOver = false;
        resetPositions();
        menuIndex = hell ? 1 : 0;
        highAtStart = currentHigh();
        lastTickNanos = System.nanoTime();
        inMenu = false;
        gameLoop.start(); //does nothing if the loop is already running
    }

    public void showMenu(){
        saveHighScores();
        confirmReset = false;
        inMenu = true;
        repaint();
    }

    //draws a line of text centred horizontally
    void centerText(Graphics g, String text, int y){
        g.drawString(text, (boardWidth - g.getFontMetrics().stringWidth(text)) / 2, y);
    }

    public void drawMenu(Graphics2D g){
        int w = boardWidth, h = boardHeight + hudHeight;
        long t = System.nanoTime() / 1_000_000L; //milliseconds: drives the small animations
        double phase = (t % 400) / 100.0;        //a chomp cycle: 0..4
        double open = phase < 2 ? phase / 2 : (4 - phase) / 2;

        g.setPaint(new GradientPaint(0, 0, new Color(8, 8, 44), 0, h, Color.BLACK));
        g.fillRect(0, 0, w, h);

        //title with a blue drop shadow
        g.setFont(font(Font.BOLD, 74));
        g.setColor(WALL_BLUE);
        centerText(g, "PAC-MAN", 153);
        g.setColor(PAC_YELLOW);
        centerText(g, "PAC-MAN", 150);

        //pacman chased by the four ghosts across the screen
        int px = (int) ((t / 6) % (w + 340)) - 60;
        Image[] chasers = {redGhostImage, pinkGhostImage, blueGhostImage, orangeGhostImage};
        for(int i = 0; i < chasers.length; i++){
            g.drawImage(chasers[i], px - 52 * (i + 1), 190, tileSize, tileSize, null);
        }
        drawPacmanShape(g, px, 190, tileSize, 'R', open);

        //the two difficulty cards
        String[] names = {"NORMAL", "HELL"};
        String[] notes = {"Ghosts wander around randomly", "Ghosts hunt you with shortest-path search"};
        Color[] accent = {new Color(110, 170, 255), new Color(235, 50, 50)};
        int[] best = {highNormal, highHell};
        int cardW = 440, cardH = 86, cardX = (w - cardW) / 2;
        for(int i = 0; i < 2; i++){
            int y = 290 + i * 114;
            boolean selected = (i == menuIndex);
            g.setColor(selected ? new Color(24, 24, 78) : new Color(12, 12, 32));
            g.fillRoundRect(cardX, y, cardW, cardH, 26, 26);
            g.setColor(selected ? accent[i] : new Color(60, 60, 95));
            g.setStroke(new BasicStroke(selected ? 4f : 2f));
            g.drawRoundRect(cardX, y, cardW, cardH, 26, 26);

            g.setFont(font(Font.BOLD, 32));
            g.setColor(selected ? accent[i] : Color.LIGHT_GRAY);
            g.drawString((i + 1) + "  " + names[i], cardX + 30, y + 40);
            g.setFont(font(Font.PLAIN, 15));
            g.setColor(selected ? Color.WHITE : Color.GRAY);
            g.drawString(notes[i], cardX + 30, y + 66);

            //the best score of that difficulty, right side of the card
            g.setFont(font(Font.BOLD, 12));
            g.setColor(Color.GRAY);
            g.drawString("BEST", cardX + cardW - 26 - g.getFontMetrics().stringWidth("BEST"), y + 30);
            g.setFont(font(Font.BOLD, 22));
            g.setColor(PAC_YELLOW);
            String value = String.valueOf(best[i]);
            g.drawString(value, cardX + cardW - 26 - g.getFontMetrics().stringWidth(value), y + 58);

            if(selected){ //a chomping pointer next to the highlighted card
                drawPacmanShape(g, cardX - 40, y + cardH / 2 - 13, 26, 'R', open);
            }
        }
        g.setStroke(new BasicStroke(1f));

        if(confirmReset){ //waiting for the second R
            g.setFont(font(Font.BOLD, 17));
            g.setColor(new Color(235, 50, 50));
            centerText(g, "Press R again to ERASE both best scores", 552);
            g.setFont(font(Font.PLAIN, 13));
            g.setColor(Color.LIGHT_GRAY);
            centerText(g, "(any other key cancels)", 574);
        }
        else if((t / 500) % 2 == 0){ //blinking prompt
            g.setFont(font(Font.BOLD, 20));
            g.setColor(PAC_YELLOW);
            centerText(g, "PRESS ENTER TO START", 560);
        }
        g.setFont(font(Font.PLAIN, 13));
        g.setColor(Color.GRAY);
        centerText(g, "UP / DOWN: choose      1 / 2: quick start      R: reset best scores", h - 66);
        centerText(g, "Arrow keys: move      M: menu      SPACE: retry after game over", h - 44);
    }

    @Override
    public void actionPerformed(ActionEvent e){
        if(inMenu){
            repaint();
            return;
        }
        if(readyTicks > 0){ //"READY!" pause: nothing moves yet
            readyTicks--;
            repaint();
            return;
        }
        move();
        lastTickNanos = System.nanoTime();
        repaint();
        if(gameOver){
            saveHighScores();
            gameLoop.stop();
        }
    }
    @Override
    public void keyTyped(KeyEvent e){}

    @Override
    public void keyPressed(KeyEvent e){}

    @Override
    public void keyReleased(KeyEvent e){

        //difficulty menu: UP/DOWN choose, ENTER/SPACE start, or 1 / N = NORMAL and 2 / H = HELL directly
        if(inMenu){
            int key = e.getKeyCode();
            if(key == KeyEvent.VK_R){ //press R twice to erase both best scores
                if(confirmReset){
                    resetHighScores();
                }
                confirmReset = !confirmReset;
                repaint();
                return;
            }
            confirmReset = false; //any other key cancels the question
            if(key == KeyEvent.VK_UP || key == KeyEvent.VK_DOWN || key == KeyEvent.VK_W || key == KeyEvent.VK_S){
                menuIndex = 1 - menuIndex;
                repaint();
            }
            else if(key == KeyEvent.VK_ENTER || key == KeyEvent.VK_SPACE){
                startGame(menuIndex == 1);
            }
            else if(key == KeyEvent.VK_1 || key == KeyEvent.VK_NUMPAD1 || key == KeyEvent.VK_N){
                startGame(false);
            }
            else if(key == KeyEvent.VK_2 || key == KeyEvent.VK_NUMPAD2 || key == KeyEvent.VK_H){
                startGame(true);
            }
            return;
        }
        if(e.getKeyCode() == KeyEvent.VK_M){
            showMenu();
            return;
        }
        if(readyTicks > 0 && !gameOver){
            return; //steering is ignored during the READY! pause
        }

        if(gameOver && e.getKeyCode() == KeyEvent.VK_SPACE){
            loadMap();
            resetPositions();
            lives = 3;
            score = 0;
            gameOver = false;
            highAtStart = currentHigh();
            lastTickNanos = System.nanoTime();
            gameLoop.start();
        }
        //System.out.println("KeyEvent: " + e.getKeyCode());
        if(e.getKeyCode() == KeyEvent.VK_UP)
            pacman.updateDirection('U');

        else if(e.getKeyCode() == KeyEvent.VK_DOWN)
            pacman.updateDirection('D');

        else if(e.getKeyCode() == KeyEvent.VK_LEFT)
            pacman.updateDirection('L');

        else if(e.getKeyCode() == KeyEvent.VK_RIGHT)
            pacman.updateDirection('R');

        if(pacman.direction == 'U')
            pacman.image = pacmanUpImage;
        else if(pacman.direction == 'D')
            pacman.image = pacmanDownImage;
        else if(pacman.direction == 'L')
            pacman.image = pacmanLeftImage;
        else if(pacman.direction == 'R')
            pacman.image = pacmanRightImage;
    }

}
