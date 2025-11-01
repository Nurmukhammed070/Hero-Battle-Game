import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// STRATEGY PATTERN
interface FireStrategy {
    void fire(Player player, List<Bullet> bullets);
}

class SingleShotStrategy implements FireStrategy {
    public void fire(Player player, List<Bullet> bullets) {
        bullets.add(new Bullet(player.x + player.width / 2 - 2, player.y - 10, 0, -8));
    }
}

class DoubleShotStrategy implements FireStrategy {
    public void fire(Player player, List<Bullet> bullets) {
        bullets.add(new Bullet(player.x + 5, player.y - 10, -2, -8));
        bullets.add(new Bullet(player.x + player.width - 10, player.y - 10, 2, -8));
    }
}

class SpreadShotStrategy implements FireStrategy {
    public void fire(Player player, List<Bullet> bullets) {
        for (int i = -2; i <= 2; i++) {
            bullets.add(new Bullet(player.x + player.width / 2 - 2, player.y - 10, i, -8));
        }
    }
}

// OBSERVER PATTERN
interface GameObserver {
    void onPlayerHit(int health);
    void onScoreChange(int score);
    void onGameOver();
}

class GameLogger implements GameObserver {
    public void onPlayerHit(int health) { System.out.println("Player hit! Health: " + health); }
    public void onScoreChange(int score) { System.out.println("Score updated: " + score); }
    public void onGameOver() { System.out.println("Game Over!"); }
}

// SINGLETON PATTERN
class GameConfig {
    private static GameConfig instance;
    public int width = 800;
    public int height = 600;
    private GameConfig() {}
    public static GameConfig getInstance() {
        if (instance == null) instance = new GameConfig();
        return instance;
    }
}

// FACTORY PATTERN
class EnemyFactory {
    public static Enemy createEnemy() {
        Random rand = new Random();
        int x = rand.nextInt(GameConfig.getInstance().width - 50);
        int speed = rand.nextInt(3) + 2;
        return new Enemy(x, 0, speed);
    }
}

// GAME CLASSES
class Player {
    int x, y, width = 40, height = 20, speed = 6, health = 100;
    FireStrategy strategy = new SingleShotStrategy();
    long lastShotTime = 0;
    int fireDelay = 300; // milliseconds

    void move(int dx) { x += dx; }

    void fire(List<Bullet> bullets) {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastShotTime >= fireDelay) {
            strategy.fire(this, bullets);
            lastShotTime = currentTime;
        }
    }
}

class Bullet {
    int x, y, dx, dy, size = 5;
    Bullet(int x, int y, int dx, int dy) { this.x = x; this.y = y; this.dx = dx; this.dy = dy; }
    void move() { x += dx; y += dy; }
}

class Enemy {
    int x, y, size = 30, speed;
    Enemy(int x, int y, int speed) { this.x = x; this.y = y; this.speed = speed; }
    void move() { y += speed; }
}

// MAIN GAME PANEL
class GamePanel extends JPanel implements ActionListener, KeyListener {
    Player player;
    List<Bullet> bullets;
    List<Enemy> enemies;
    List<GameObserver> observers;
    Timer timer;
    int score;
    boolean left, right, shooting, gameOver;

    public GamePanel() {
        setPreferredSize(new Dimension(GameConfig.getInstance().width, GameConfig.getInstance().height));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(this);
        observers = new ArrayList<>();
        addObserver(new GameLogger());
        startGame();
        timer = new Timer(20, this);
        timer.start();
    }

    void startGame() {
        player = new Player();
        player.x = GameConfig.getInstance().width / 2 - player.width / 2;
        player.y = GameConfig.getInstance().height - 60;
        bullets = new ArrayList<>();
        enemies = new ArrayList<>();
        score = 0;
        player.health = 100;
        gameOver = false;
    }

    void addObserver(GameObserver o) { observers.add(o); }
    void notifyPlayerHit() { observers.forEach(o -> o.onPlayerHit(player.health)); }
    void notifyScoreChange() { observers.forEach(o -> o.onScoreChange(score)); }
    void notifyGameOver() { observers.forEach(GameObserver::onGameOver); }

    public void actionPerformed(ActionEvent e) {
        if (gameOver) return;
        if (left && player.x > 0) player.move(-player.speed);
        if (right && player.x + player.width < getWidth()) player.move(player.speed);
        if (shooting) player.fire(bullets);

        for (Bullet b : new ArrayList<>(bullets)) {
            b.move();
            if (b.y < 0) bullets.remove(b);
        }

        if (Math.random() < 0.03) enemies.add(EnemyFactory.createEnemy());
        for (Enemy en : new ArrayList<>(enemies)) {
            en.move();
            if (en.y > getHeight()) {
                enemies.remove(en);
                player.health -= 10;
                notifyPlayerHit();
                if (player.health <= 0) {
                    gameOver = true;
                    notifyGameOver();
                }
            }
        }

        for (Enemy en : new ArrayList<>(enemies)) {
            for (Bullet b : new ArrayList<>(bullets)) {
                if (new Rectangle(b.x, b.y, b.size, b.size).intersects(new Rectangle(en.x, en.y, en.size, en.size))) {
                    enemies.remove(en);
                    bullets.remove(b);
                    score += 10;
                    notifyScoreChange();
                    break;
                }
            }
        }

        repaint();
    }

    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (gameOver) {
            g.setColor(Color.RED);
            g.setFont(new Font("Arial", Font.BOLD, 40));
            g.drawString("GAME OVER", getWidth() / 2 - 120, getHeight() / 2);
            g.setFont(new Font("Arial", Font.PLAIN, 20));
            g.drawString("Press R to Restart", getWidth() / 2 - 90, getHeight() / 2 + 40);
            return;
        }

        // Player
        g.setColor(Color.GREEN);
        g.fillRect(player.x, player.y, player.width, player.height);

        // Bullets
        g.setColor(Color.YELLOW);
        for (Bullet b : bullets) g.fillRect(b.x, b.y, b.size, b.size);

        // Enemies
        g.setColor(Color.RED);
        for (Enemy en : enemies) g.fillRect(en.x, en.y, en.size, en.size);

        // Score and Health
        g.setColor(Color.WHITE);
        g.drawString("Score: " + score, 20, 20);
        g.drawString("Health: " + player.health, 20, 40);

        // Cooldown
        g.setColor(Color.CYAN);
        int cooldownWidth = (int) ((System.currentTimeMillis() - player.lastShotTime) * 100 / player.fireDelay);
        if (cooldownWidth > 100) cooldownWidth = 100;
        g.drawString("Cooldown", 20, 60);
        g.fillRect(90, 50, cooldownWidth, 10);

        g.drawString("1=Single  2=Double  3=Spread", getWidth() - 200, 20);
    }

    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_LEFT) left = true;
        if (code == KeyEvent.VK_RIGHT) right = true;
        if (code == KeyEvent.VK_SPACE) shooting = true;
        if (code == KeyEvent.VK_1) player.strategy = new SingleShotStrategy();
        if (code == KeyEvent.VK_2) player.strategy = new DoubleShotStrategy();
        if (code == KeyEvent.VK_3) player.strategy = new SpreadShotStrategy();
        if (code == KeyEvent.VK_R) startGame();
    }

    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_LEFT) left = false;
        if (code == KeyEvent.VK_RIGHT) right = false;
        if (code == KeyEvent.VK_SPACE) shooting = false;
    }

    public void keyTyped(KeyEvent e) {}
}

// MAIN
public class SpaceShooterGame {
    public static void main(String[] args) {
        JFrame frame = new JFrame("Space Shooter");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(new GamePanel());
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}