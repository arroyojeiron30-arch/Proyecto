import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;

public class LabyrinthOfShadows extends JFrame {

    public LabyrinthOfShadows() {
        setTitle("Labyrinth of Shadows");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        
        GamePanel gamePanel = new GamePanel();
        add(gamePanel);
        
        pack(); // Ajusta la ventana 
        setLocationRelativeTo(null); // Se centra en la pantalla
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            LabyrinthOfShadows game = new LabyrinthOfShadows();
            game.setVisible(true);
        });
    }

    
    //##########################################################################MÓDULO: PANEL PRINCIPAL, LE PUSE UN LOOP Y TMB ESTA EL PANEL PRINCIPAL#####################################################################################
    
    private class GamePanel extends JPanel implements ActionListener {
        private final int TILE_SIZE = 40;
        private final int GRID_ROWS = 15;
        private final int GRID_COLS = 15;
        
        private Timer timer;
        private Maze maze;
        private Player player;
        private List<Enemy> enemies;
        private GameState gameState;
        private int score;
        private long startTime;

        public GamePanel() {
            setPreferredSize(new Dimension(GRID_COLS * TILE_SIZE, GRID_ROWS * TILE_SIZE + 50)); // +50 para el HUD
            setFocusable(true);
            requestFocusInWindow();

            initGame();

            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (gameState == GameState.PLAYING) {
                        handlePlayerInput(e.getKeyCode());
                    } else if (gameState == GameState.GAME_OVER || gameState == GameState.WIN) {
                        if (e.getKeyCode() == KeyEvent.VK_R) {
                            initGame(); // Reiniciar
                        }
                    }
                }
            });

            timer = new Timer(150, this); // 150ms por tick para que no haya mucho lag
            timer.start();
        }

        private void initGame() {
            maze = new Maze(GRID_ROWS, GRID_COLS);
            player = new Player(1, 1);
            enemies = new ArrayList<>();
            enemies.add(new Enemy(5, 5, 5, 1, 0)); // Enemigo que patrulla horizontalmente
            enemies.add(new Enemy(9, 9, 5, 0, 1)); // Enemigo que patrulla verticalmente
            enemies.add(new Enemy(13, 3, 6, -1, 0)); // Enemigo que patrulla hacia la izquierda
            
            gameState = GameState.PLAYING;
            score = 0;
            startTime = System.currentTimeMillis();
        }

        private void handlePlayerInput(int keyCode) {
            int dx = 0, dy = 0;
            switch (keyCode) {
                case KeyEvent.VK_UP: case KeyEvent.VK_W: dy = -1; break;
                case KeyEvent.VK_DOWN: case KeyEvent.VK_S: dy = 1; break;
                case KeyEvent.VK_LEFT: case KeyEvent.VK_A: dx = -1; break;
                case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: dx = 1; break;
            }
            movePlayer(dx, dy);
        }

        private void movePlayer(int dx, int dy) {
            int newX = player.x + dx;
            int newY = player.y + dy;

            if (maze.isWalkable(newX, newY)) {
                int tile = maze.getTile(newX, newY);
                
                // recolección y puertas
                if (tile == Maze.KEY) {
                    player.hasKey = true;
                    maze.setTile(newX, newY, Maze.EMPTY);
                    score += 100;
                } else if (tile == Maze.DOOR) {
                    if (player.hasKey) {
                        maze.setTile(newX, newY, Maze.EMPTY);
                        player.hasKey = false;
                    } else {
                        return; // No tiene llave, no se mueve
                    }
                } else if (tile == Maze.EXIT) {
                    gameState = GameState.WIN;
                    score += 500; // Un bonus si gana
                }

                player.x = newX;
                player.y = newY;
            }
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            if (gameState == GameState.PLAYING) {
                updateEnemies();
                checkCollisions();
                // Actualiza la puntuación por tiempo 
            }
            repaint();
        }

        private void updateEnemies() {
            for (Enemy enemy : enemies) {
                // persecución
                double distance = Math.hypot(player.x - enemy.x, player.y - enemy.y);
                if (distance <= 5.0) { // Rango de detección
                    enemy.chase(player.x, player.y, maze);
                } else {
                    enemy.patrol(maze);
                }
            }
        }

        private void checkCollisions() {
            for (Enemy enemy : enemies) {
                if (player.x == enemy.x && player.y == enemy.y) {
                    player.lives--;
                    if (player.lives <= 0) {
                        gameState = GameState.GAME_OVER;
                    } else {
                        // Respawn al inicio si tiene vidas
                        player.x = 1;
                        player.y = 1;
                    }
                }
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Esta parte es como donde se crea graficamente el laberinto 
            for (int row = 0; row < GRID_ROWS; row++) {
                for (int col = 0; col < GRID_COLS; col++) {
                    int x = col * TILE_SIZE;
                    int y = row * TILE_SIZE + 50; // Offset para HUD
                    int tile = maze.getTile(col, row);

                    switch (tile) {
                        case Maze.WALL:
                            g2d.setColor(new Color(40, 40, 40));
                            g2d.fillRect(x, y, TILE_SIZE, TILE_SIZE);
                            g2d.setColor(new Color(60, 60, 60));
                            g2d.drawRect(x, y, TILE_SIZE, TILE_SIZE);
                            break;
                        case Maze.EMPTY:
                            g2d.setColor(new Color(200, 200, 200));
                            g2d.fillRect(x, y, TILE_SIZE, TILE_SIZE);
                            break;
                        case Maze.KEY:
                            g2d.setColor(new Color(200, 200, 200));
                            g2d.fillRect(x, y, TILE_SIZE, TILE_SIZE);
                            g2d.setColor(Color.YELLOW);
                            g2d.fillOval(x + 10, y + 10, 20, 20);
                            break;
                        case Maze.DOOR:
                            g2d.setColor(new Color(139, 69, 19));
                            g2d.fillRect(x, y, TILE_SIZE, TILE_SIZE);
                            g2d.setColor(Color.BLACK);
                            g2d.drawRect(x, y, TILE_SIZE, TILE_SIZE);
                            g2d.fillOval(x + 28, y + 20, 6, 6); // Picaporte
                            break;
                        case Maze.EXIT:
                            g2d.setColor(new Color(200, 200, 200));
                            g2d.fillRect(x, y, TILE_SIZE, TILE_SIZE);
                            g2d.setColor(new Color(0, 200, 0));
                            g2d.fillRect(x + 5, y + 5, TILE_SIZE - 10, TILE_SIZE - 10);
                            g2d.setColor(Color.WHITE);
                            g2d.setFont(new Font("Arial", Font.BOLD, 16));
                            g2d.drawString("S", x + 14, y + 28);
                            break;
                    }
                }
            }

            // Aca se crean los enemigos que van a ser unos como cuadros rojos con ojos
            for (Enemy enemy : enemies) {
                int ex = enemy.x * TILE_SIZE;
                int ey = enemy.y * TILE_SIZE + 50;
                g2d.setColor(Color.RED);
                // Dibujamos un fantasma 
                g2d.fillArc(ex + 5, ey + 5, 30, 30, 180, 180);
                g2d.fillRect(ex + 5, ey + 20, 30, 15);
                g2d.fillRect(ex + 10, ey + 30, 5, 5);
                g2d.fillRect(ex + 25, ey + 30, 5, 5);
                // Ojos
                g2d.setColor(Color.WHITE);
                g2d.fillOval(ex + 12, ey + 15, 7, 7);
                g2d.fillOval(ex + 22, ey + 15, 7, 7);
                g2d.setColor(Color.BLACK);
                g2d.fillOval(ex + 14, ey + 17, 3, 3);
                g2d.fillOval(ex + 24, ey + 17, 3, 3);
            }

            // Aca dibujamos el player que va a ser una bolita azul con ojos
            int px = player.x * TILE_SIZE;
            int py = player.y * TILE_SIZE + 50;
            g2d.setColor(new Color(50, 100, 255));
            g2d.fillOval(px + 5, py + 5, 30, 30);
            g2d.setColor(Color.WHITE);
            g2d.fillOval(px + 13, py + 15, 5, 5);
            g2d.fillOval(px + 23, py + 15, 5, 5);
            g2d.setColor(Color.BLACK);
            g2d.fillOval(px + 14, py + 16, 3, 3);
            g2d.fillOval(px + 24, py + 16, 3, 3);

            // Dibujamos el HUD 
            g2d.setColor(Color.DARK_GRAY);
            g2d.fillRect(0, 0, getWidth(), 50);
            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("Monospaced", Font.BOLD, 16));
            
            long timeElapsed = (System.currentTimeMillis() - startTime) / 1000;
            int finalScore = score - (int)timeElapsed * 2; // El tiempo reduce la puntuación

            g2d.drawString("Vidas: " + player.lives, 10, 30);
            g2d.drawString("Llave: " + (player.hasKey ? "Sí" : "No"), 120, 30);
            g2d.drawString("Puntuación: " + finalScore, 260, 30);
            g2d.drawString("Tiempo: " + timeElapsed + "s", 470, 30);

            // Pantallas de Game Over y Win
            if (gameState == GameState.GAME_OVER || gameState == GameState.WIN) {
                g2d.setColor(new Color(0, 0, 0, 180));
                g2d.fillRect(0, 0, getWidth(), getHeight());
                
                g2d.setFont(new Font("Arial", Font.BOLD, 40));
                g2d.setColor(gameState == GameState.WIN ? Color.GREEN : Color.RED);
                String msg = gameState == GameState.WIN ? "¡VICTORIA!" : "GAME OVER";
                g2d.drawString(msg, (getWidth() - g2d.getFontMetrics().stringWidth(msg)) / 2, getHeight() / 2 - 20);
                
                g2d.setFont(new Font("Arial", Font.PLAIN, 20));
                g2d.setColor(Color.WHITE);
                g2d.drawString("Puntuación Final: " + finalScore, (getWidth() - g2d.getFontMetrics().stringWidth("Puntuación Final: " + finalScore)) / 2, getHeight() / 2 + 20);
                g2d.drawString("Presiona 'R' para reiniciar", (getWidth() - g2d.getFontMetrics().stringWidth("Presiona 'R' para reiniciar")) / 2, getHeight() / 2 + 50);
            }
        }
    }

    
    //##############################################################################################MÓDULO: LABERINTO##########################################################################
    
    private class Maze {
        public static final int EMPTY = 0;
        public static final int WALL = 1;
        public static final int KEY = 2;
        public static final int DOOR = 3;
        public static final int EXIT = 4;

        private int[][] grid;

        public Maze(int rows, int cols) {
            grid = new int[rows][cols];
            // Mapa, solo voy a crear uno pq me da pereza mas jajjaja
            int[][] layout = {
                {1,1,1,1,1,1,1,1,1,1,1,1,1,1,1},
                {1,0,0,0,1,0,0,0,0,0,1,0,0,0,1},
                {1,0,1,0,1,0,1,1,1,0,1,0,1,0,1},
                {1,0,1,0,0,0,0,0,1,0,0,0,1,0,1},
                {1,0,1,1,1,1,1,0,1,1,1,1,1,0,1},
                {1,0,0,0,0,0,1,0,0,0,0,0,0,0,1},
                {1,1,1,0,1,0,1,1,1,1,1,0,1,1,1},
                {1,2,0,0,1,0,0,0,0,0,0,0,0,2,1},
                {1,1,1,0,1,1,1,1,1,0,1,1,1,1,1},
                {1,0,0,0,0,0,0,0,1,0,0,0,0,0,1},
                {1,0,1,1,1,1,1,0,1,1,1,1,1,0,1},
                {1,0,0,0,0,0,1,0,0,0,0,0,0,0,1},
                {1,0,1,1,1,0,1,1,1,3,1,1,1,0,1},
                {1,0,0,0,1,0,0,0,0,0,0,0,1,4,1},
                {1,1,1,1,1,1,1,1,1,1,1,1,1,1,1}
            };
            for (int r = 0; r < rows; r++) {
                System.arraycopy(layout[r], 0, grid[r], 0, cols);
            }
        }

        public int getTile(int x, int y) {
            if (x < 0 || x >= grid[0].length || y < 0 || y >= grid.length) return WALL;
            return grid[y][x];
        }

        public void setTile(int x, int y, int value) {
            grid[y][x] = value;
        }

        public boolean isWalkable(int x, int y) {
            int tile = getTile(x, y);
            return tile != WALL;
        }
    }

    //##############################################################################################MÓDULO: JUGADOR##########################################################################
    
    private class Player {
        int x, y;
        int lives = 3;
        boolean hasKey = false;

        public Player(int startX, int startY) {
            this.x = startX;
            this.y = startY;
        }
    }

    
    //####################################################################MÓDULO: ENEMIGOS USANDO IAAAAAAAAAA#########################################################################
    
    private class Enemy {
        int x, y;
        private int patrolLimit;
        private int startX, startY;
        private int dirX, dirY;
        private int stepsCount;

        public Enemy(int startX, int startY, int patrolLimit, int dirX, int dirY) {
            this.x = startX;
            this.y = startY;
            this.startX = startX;
            this.startY = startY;
            this.patrolLimit = patrolLimit;
            this.dirX = dirX;
            this.dirY = dirY;
            this.stepsCount = 0;
        }

        public void patrol(Maze maze) {
            int nextX = x + dirX;
            int nextY = y + dirY;

            if (maze.isWalkable(nextX, nextY) && stepsCount < patrolLimit) {
                x = nextX;
                y = nextY;
                stepsCount++;
            } else {
                // invierte la dirección
                dirX = -dirX;
                dirY = -dirY;
                stepsCount = 0;
            }
        }

        public void chase(int targetX, int targetY, Maze maze) {
            int dx = targetX - x;
            int dy = targetY - y;

            // decision de el movimiento
            int moveX = 0, moveY = 0;
            if (Math.abs(dx) > Math.abs(dy)) {
                moveX = (int) Math.signum(dx);
            } else {
                moveY = (int) Math.signum(dy);
            }

            // trata de moverse, si hay una pard logicamente choca entonces trata x otro lado
            if (maze.isWalkable(x + moveX, y + moveY)) {
                x += moveX;
                y += moveY;
            } else if (moveX != 0 && maze.isWalkable(x, y + (int) Math.signum(dy))) {
                y += (int) Math.signum(dy);
            } else if (moveY != 0 && maze.isWalkable(x + (int) Math.signum(dx), y)) {
                x += (int) Math.signum(dx);
            }
        }
    }

    
    //##########################################################################ENUM: ESTADOS DEL JUEGO##########################################################################

    private enum GameState {
        PLAYING, GAME_OVER, WIN
    }
}

//FIN DE MI JUEGO JULITO, ANTEAYER MI TIO FUE A MI CASA Y DE UNA VEZ LE PEDI AYUDA JAJAJA, EL ME EXPLICO COMO HACER LA INTERFAZ GRAFICA Y VARIAS COSAS MÁS