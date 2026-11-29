import java.awt.*;
import javax.swing.*;
import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import java.awt.event.KeyListener;
import java.awt.event.KeyEvent;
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

        //constructor for Block
        Block(Image image, int x, int y, int width, int height){
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.image = image;
            this.startx = x;
            this.starty = y;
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
        setPreferredSize(new Dimension(boardWidth, boardHeight));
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

        //ever 50 mil sec, we will call rhe action performed function
        //so every 20fps we will redraw the table
        gameLoop = new Timer(50, this); 
        gameLoop.start();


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
    public void paintComponent(Graphics g){
        super.paintComponent(g);
        draw(g);
    }

    public void draw(Graphics g){
        if(inMenu){
            drawMenu(g);
            return;
        }
        g.drawImage(pacman.image, pacman.x, pacman.y, pacman.width, pacman.height, null);
        
        for(Block ghost: ghosts)
            g.drawImage(ghost.image, ghost.x, ghost.y, ghost.width, ghost.height, null);
        
        for(Block wall: walls)
            g.drawImage(wall.image, wall.x, wall.y, wall.width, wall.height, null);
        
        g.setColor(Color.WHITE);
        for(Block food: foods)
            g.fillRect(food.x, food.y, food.width, food.height);

        //Score
        g.setFont(new Font("Arial", Font.PLAIN, 18));
        if(gameOver){
            g.drawString("Game Over: " + String.valueOf(score), tileSize/2, tileSize/2);

        }
        else{
            g.drawString("x" + String.valueOf(lives) + " Score: "+ String.valueOf(score), tileSize/2, tileSize/2);
        }

        //difficulty label (top right)
        String label = hellMode ? "HELL" : "NORMAL";
        int labelWidth = g.getFontMetrics().stringWidth(label);
        int labelX = boardWidth - tileSize/2 - labelWidth;
        g.setColor(Color.BLACK);
        g.fillRect(labelX - 4, 0, labelWidth + 8, tileSize/2 + 8); //dark backing so the label is readable on the wall tiles
        g.setColor(hellMode ? Color.RED : Color.WHITE);
        g.drawString(label, labelX, tileSize/2);

        if(gameOver){
            g.setColor(Color.BLACK);
            g.fillRect(0, boardHeight/2 - 24, boardWidth, 48);
            g.setColor(Color.YELLOW);
            g.setFont(new Font("Arial", Font.BOLD, 20));
            centerText(g, "SPACE = retry     M = menu", boardHeight/2 + 7);
        }

    }
    
    public void move(){
        ticks++;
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
        inMenu = false;
        gameLoop.start(); //does nothing if the loop is already running
    }

    public void showMenu(){
        inMenu = true;
        repaint();
    }

    //draws a line of text centred horizontally
    void centerText(Graphics g, String text, int y){
        g.drawString(text, (boardWidth - g.getFontMetrics().stringWidth(text)) / 2, y);
    }

    public void drawMenu(Graphics g){
        g.setColor(Color.YELLOW);
        g.setFont(new Font("Arial", Font.BOLD, 56));
        centerText(g, "PAC-MAN", 170);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.PLAIN, 22));
        centerText(g, "Choose a difficulty", 240);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 32));
        centerText(g, "1  -  NORMAL", 330);
        g.setColor(Color.LIGHT_GRAY);
        g.setFont(new Font("Arial", Font.PLAIN, 16));
        centerText(g, "ghosts wander around randomly", 358);

        g.setColor(Color.RED);
        g.setFont(new Font("Arial", Font.BOLD, 32));
        centerText(g, "2  -  HELL", 440);
        g.setColor(Color.LIGHT_GRAY);
        g.setFont(new Font("Arial", Font.PLAIN, 16));
        centerText(g, "ghosts hunt you with shortest-path search (BFS)", 468);

        g.setColor(Color.GRAY);
        g.setFont(new Font("Arial", Font.PLAIN, 14));
        centerText(g, "Arrow keys: move     M: back to this menu", boardHeight - 50);
    }

    @Override
    public void actionPerformed(ActionEvent e){
        if(inMenu){
            repaint();
            return;
        }
        move();
        repaint();
        if(gameOver){
            gameLoop.stop();
        }
    }
    @Override
    public void keyTyped(KeyEvent e){}

    @Override
    public void keyPressed(KeyEvent e){}

    @Override
    public void keyReleased(KeyEvent e){

        //difficulty menu: 1 / N = NORMAL, 2 / H = HELL
        if(inMenu){
            int key = e.getKeyCode();
            if(key == KeyEvent.VK_1 || key == KeyEvent.VK_NUMPAD1 || key == KeyEvent.VK_N){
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

        if(gameOver && e.getKeyCode() == KeyEvent.VK_SPACE){
            loadMap();
            resetPositions();
            lives = 3;
            score = 0;
            gameOver = false;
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
