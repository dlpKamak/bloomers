import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

/*
 A refactored Dxball1 converted from an old Applet-style implementation to a
 standalone Swing component with the same public lifecycle methods used by the
 DxballLauncher. The implementation is intentionally self-contained (Ball,
 RectBlock, Bar, Message) so it compiles standalone.
*/
public class Dxball1 extends JPanel implements Runnable, KeyListener, MouseListener {
    // allow external launcher access if needed
    public Thread th;

    private RectBlock[] blocks = new RectBlock[24];
    private Ball ball;
    private Bar bar;
    private Message mes;

    private volatile boolean running = false; // game loop running flag
    private volatile boolean started = false; // game started by user

    private Image dbImage;

    private String statusLine = "";
    private static Font ff = new Font("Arial", Font.BOLD, 20);
    private int score = 0;

    public Dxball1() {
        setPreferredSize(new Dimension(670, 340));
        setBackground(Color.DARK_GRAY);
        setFocusable(true);
        addKeyListener(this);
        addMouseListener(this);
        init();
    }

    // keep compatibility with Applet-style lifecycle used by the launcher
    public void init() {
        // create blocks: 8 columns x 3 rows (24 blocks)
        int startX = 30;
        int startY = 30;
        int col = 0;
        for (int c = 0; c < 8; c++) {
            int x = startX + c * 50;
            for (int r = 0; r < 3; r++) {
                int idx = c * 3 + r;
                blocks[idx] = new RectBlock(x, startY + r * 20);
                blocks[idx].visible = true;
            }
        }

        mes = new Message();
        ball = new Ball(90, 250);
        bar = new Bar(70);

        score = 0;
        statusLine = "Click to start";
    }

    public void start() {
        // create thread but don't start until user clicks (preserve original behavior)
        if (th == null || !th.isAlive()) {
            th = new Thread(this, "Dxball-Thread");
        }
        // don't start here; mousePressed will start the thread so the user has control
    }

    public void stop() {
        running = false;
        // thread will exit
    }

    @Override
    public void run() {
        running = true;
        while (running) {
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            if (!started) continue; // wait until user starts the game (mouse click)

            // move ball
            ball.update();

            // collisions
            // wall collisions
            if (ball.x <= 0 || ball.x >= 410) {
                ball.dx = -ball.dx;
            }
            if (ball.y <= 0) {
                ball.dy = -ball.dy;
            }

            // bar collision
            if (ball.getRect().intersects(bar.getRect())) {
                ball.dy = -Math.abs(ball.dy);
                // nudge ball up so it doesn't get stuck inside the bar
                ball.y = bar.y - ball.size - 1;
            }

            // block collisions
            for (int i = 0; i < blocks.length; i++) {
                RectBlock b = blocks[i];
                if (b != null && b.visible && ball.getRect().intersects(b.getRect())) {
                    b.visible = false;
                    score += 10;
                    // reflect ball's vertical direction
                    ball.dy = -ball.dy;
                    break;
                }
            }

            // check lose condition (ball below bar)
            if (ball.y > getHeight()) {
                statusLine = "Game Over!";
                started = false;
                running = false;
            }

            // check win condition
            boolean anyVisible = false;
            for (RectBlock b : blocks) {
                if (b != null && b.visible) { anyVisible = true; break; }
            }
            if (!anyVisible) {
                statusLine = "You Won!";
                started = false;
                running = false;
            }

            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;

        // HUD
        g2.setFont(new Font("Arial", Font.PLAIN, 14));
        g2.setColor(Color.LIGHT_GRAY);
        g2.drawString("Score: " + score, 480, 50);
        g2.drawString("Status: " + statusLine, 480, 70);

        // play area
        g2.setColor(Color.BLACK);
        g2.fillRect(20, 20, 410, 300);

        // draw blocks
        for (RectBlock b : blocks) {
            if (b != null && b.visible) b.paint(g2);
        }

        // draw ball and bar
        ball.paint(g2);
        bar.paint(g2);

        // draw messages
        g2.setFont(ff);
        g2.setColor(Color.RED);
        if (!started && !running) {
            g2.drawString(statusLine, 100, 200);
        }
    }

    // KeyListener
    public void keyTyped(KeyEvent e) {}
    public void keyReleased(KeyEvent e) {}
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_LEFT) {
            bar.x = Math.max(25, bar.x - 10);
            repaint();
        } else if (code == KeyEvent.VK_RIGHT) {
            bar.x = Math.min(365, bar.x + 10);
            repaint();
        }
    }

    // MouseListener: start game on click
    public void mousePressed(MouseEvent e) {
        if (!started) {
            started = true;
            statusLine = "Running";
            // ensure thread is started exactly once
            if (th == null || !th.isAlive()) {
                th = new Thread(this, "Dxball-Thread");
                th.start();
            } else {
                // if thread exists but was stopped, create and start a fresh one
                if (!th.isAlive()) {
                    th = new Thread(this, "Dxball-Thread");
                    th.start();
                }
            }
        }
    }
    public void mouseClicked(MouseEvent e) {}
    public void mouseReleased(MouseEvent e) {}
    public void mouseEntered(MouseEvent e) {}
    public void mouseExited(MouseEvent e) {}

    // --- inner classes ---
    static class RectBlock {
        int x, y; int w = 40; int h = 15; boolean visible = true;
        RectBlock(int x, int y) { this.x = x; this.y = y; }
        Rectangle getRect() { return new Rectangle(x, y, w, h); }
        void paint(Graphics2D g) {
            g.setColor(Color.ORANGE);
            g.fillRect(x, y, w, h);
            g.setColor(Color.DARK_GRAY);
            g.drawRect(x, y, w, h);
        }
    }

    class Ball {
        int x, y; int size = 8; int dx = 2; int dy = -2;
        Ball(int x, int y) { this.x = x; this.y = y; }
        Rectangle getRect() { return new Rectangle(x, y, size, size); }
        void update() { x += dx; y += dy; }
        void paint(Graphics2D g) {
            g.setColor(Color.WHITE);
            g.fillOval(x, y, size, size);
        }
    }

    class Bar {
        int x; int y = 270; int w = 60; int h = 10;
        Bar(int x) { this.x = x; }
        Rectangle getRect() { return new Rectangle(x, y, w, h); }
        void paint(Graphics2D g) {
            g.setColor(Color.GRAY);
            g.fillRect(x, y, w, h);
        }
    }

    class Message {
        void paint(Graphics2D g) {
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, 400, 300);
            g.setColor(Color.RED);
            g.setFont(Dxball1.ff);
            g.drawString("YOU HAVE WON THE GAME", 160, 180);
            g.drawString("Your Score is:" + score, 160, 200);
        }
    }
}
