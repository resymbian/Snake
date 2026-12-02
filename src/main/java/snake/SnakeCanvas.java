package snake;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;

/**
 * The whole game: one canvas, one loop, no menus.
 *
 * Keys: arrows / 2-4-6-8 to steer, FIRE or 5 to start, pause and restart,
 * left soft key toggles pause, right soft key quits.
 */
public class SnakeCanvas extends Canvas implements Runnable {

    private static final int READY = 0;
    private static final int RUNNING = 1;
    private static final int PAUSED = 2;
    private static final int OVER = 3;

    private static final int COLOR_BG = 0x08120A;
    private static final int COLOR_FIELD = 0x0C1E10;
    private static final int COLOR_GRID = 0x132A17;
    private static final int COLOR_BODY = 0x3DDC4A;
    private static final int COLOR_BODY_ALT = 0x2FBF3C;
    private static final int COLOR_HEAD = 0xA8F57A;
    private static final int COLOR_FOOD = 0xE53935;
    private static final int COLOR_FOOD_SHINE = 0xFF8A80;
    private static final int COLOR_TEXT = 0xF2F5F2;
    private static final int COLOR_DIM = 0x8FA38F;
    private static final int COLOR_ACCENT = 0xFFD54F;
    private static final int COLOR_PANEL = 0x0A1A10;

    private static final int BASE_TICK_MS = 160;
    private static final int MIN_TICK_MS = 65;

    private final SnakeMIDlet midlet;

    private int state = READY;
    private Thread thread;
    private boolean alive = true;

    private int w;
    private int h;
    private int topBar;
    private int cell;
    private int cols;
    private int rows;
    private int originX;
    private int originY;

    private int[] sx;
    private int[] sy;
    private int length;

    private int dirX;
    private int dirY;
    private int nextDirX;
    private int nextDirY;

    private int foodX;
    private int foodY;

    private int score;
    private int best;
    private int apples;
    private int tickMs;

    private Font font;

    SnakeCanvas(SnakeMIDlet midlet) {
        this.midlet = midlet;
        best = HighScore.read();
        font = Font.getFont(Font.FACE_SYSTEM, Font.STYLE_BOLD, Font.SIZE_SMALL);
        setFullScreenMode(true);
        thread = new Thread(this);
        thread.start();
    }

    // ---------------------------------------------------------------- loop

    public void run() {
        while (alive) {
            long start = System.currentTimeMillis();
            if (state == RUNNING) {
                step();
            }
            repaint();
            long elapsed = System.currentTimeMillis() - start;
            long wait = tickMs - elapsed;
            if (wait < 10) {
                wait = 10;
            }
            try {
                Thread.sleep(wait);
            } catch (InterruptedException e) {
                break;
            }
        }
    }

    void onPause() {
        if (state == RUNNING) {
            state = PAUSED;
        }
        repaint();
    }

    void onResume() {
        repaint();
    }

    void onDestroy() {
        alive = false;
        thread = null;
    }

    // --------------------------------------------------------------- state

    protected void sizeChanged(int newW, int newH) {
        w = newW;
        h = newH;
        layout();
        if (length == 0) {
            reset();
        }
        repaint();
    }

    private void layout() {
        topBar = Math.max(16, font.getHeight() + 4);
        cell = (w - 8) / 20;
        int cellH = (h - topBar - 8) / 22;
        if (cellH < cell) {
            cell = cellH;
        }
        if (cell < 4) {
            cell = 4;
        }
        cols = (w - 4) / cell;
        rows = (h - topBar - 4) / cell;
        if (cols < 6) {
            cols = 6;
        }
        if (rows < 6) {
            rows = 6;
        }
        originX = (w - cols * cell) / 2;
        originY = topBar + ((h - topBar) - rows * cell) / 2;

        int capacity = cols * rows;
        if (sx == null || sx.length < capacity) {
            sx = new int[capacity + 1];
            sy = new int[capacity + 1];
        }
    }

    private void reset() {
        length = 4;
        int cx = cols / 2;
        int cy = rows / 2;
        for (int i = 0; i < length; i++) {
            sx[i] = cx - i;
            sy[i] = cy;
        }
        dirX = 1;
        dirY = 0;
        nextDirX = 1;
        nextDirY = 0;
        score = 0;
        apples = 0;
        tickMs = BASE_TICK_MS;
        state = READY;
        placeFood();
    }

    private void startGame() {
        reset();
        state = RUNNING;
    }

    private void gameOver() {
        state = OVER;
        if (score > best) {
            best = score;
            HighScore.write(best);
        }
    }

    private void step() {
        dirX = nextDirX;
        dirY = nextDirY;

        int nx = sx[0] + dirX;
        int ny = sy[0] + dirY;

        if (nx < 0 || ny < 0 || nx >= cols || ny >= rows) {
            gameOver();
            return;
        }

        boolean grow = (nx == foodX && ny == foodY);
        int bodyLimit = grow ? length : length - 1;
        for (int i = 0; i < bodyLimit; i++) {
            if (sx[i] == nx && sy[i] == ny) {
                gameOver();
                return;
            }
        }

        int last = grow ? length : length - 1;
        if (last >= sx.length) {
            last = sx.length - 1;
        }
        for (int i = last; i > 0; i--) {
            sx[i] = sx[i - 1];
            sy[i] = sy[i - 1];
        }
        sx[0] = nx;
        sy[0] = ny;

        if (grow) {
            if (length < sx.length - 1) {
                length++;
            }
            score += 10;
            apples++;
            tickMs = BASE_TICK_MS - (apples / 4) * 8;
            if (tickMs < MIN_TICK_MS) {
                tickMs = MIN_TICK_MS;
            }
            placeFood();
        }
    }

    private void placeFood() {
        int capacity = cols * rows;
        int free = capacity - length;
        if (free <= 0) {
            foodX = -1;
            foodY = -1;
            return;
        }
        int target = rand(free);
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < cols; x++) {
                if (!occupies(x, y)) {
                    if (target == 0) {
                        foodX = x;
                        foodY = y;
                        return;
                    }
                    target--;
                }
            }
        }
        foodX = -1;
        foodY = -1;
    }

    private boolean occupies(int x, int y) {
        for (int i = 0; i < length; i++) {
            if (sx[i] == x && sy[i] == y) {
                return true;
            }
        }
        return false;
    }

    private int rand(int bound) {
        if (bound <= 0) {
            return 0;
        }
        long v = System.currentTimeMillis() * 1103515245L + (apples + 1) * 12345L;
        v = (v >>> 16) & 0x7fffffffL;
        return (int) (v % bound);
    }

    // ---------------------------------------------------------------- draw

    protected void paint(Graphics g) {
        if (w == 0 || cols == 0) {
            w = getWidth();
            h = getHeight();
            layout();
            if (length == 0) {
                reset();
            }
        }

        g.setColor(COLOR_BG);
        g.fillRect(0, 0, w, h);

        int fieldW = cols * cell;
        int fieldH = rows * cell;

        g.setColor(COLOR_FIELD);
        g.fillRect(originX, originY, fieldW, fieldH);

        g.setColor(COLOR_GRID);
        for (int x = 1; x < cols; x++) {
            g.drawLine(originX + x * cell, originY,
                    originX + x * cell, originY + fieldH - 1);
        }
        for (int y = 1; y < rows; y++) {
            g.drawLine(originX, originY + y * cell,
                    originX + fieldW - 1, originY + y * cell);
        }

        paintFood(g);

        for (int i = length - 1; i >= 0; i--) {
            paintSegment(g, i);
        }

        paintHud(g);

        if (state == READY) {
            paintPanel(g, "SNAKE", "Press OK to play");
        } else if (state == PAUSED) {
            paintPanel(g, "PAUSED", "OK to continue");
        } else if (state == OVER) {
            paintPanel(g, "GAME OVER", "Score " + score + "  -  OK to retry");
        }
    }

    private void paintSegment(Graphics g, int i) {
        int x = originX + sx[i] * cell;
        int y = originY + sy[i] * cell;
        int size = cell;

        if (i == 0) {
            g.setColor(COLOR_HEAD);
            g.fillRoundRect(x, y, size, size, size / 2, size / 2);
        } else {
            g.setColor((i & 1) == 0 ? COLOR_BODY : COLOR_BODY_ALT);
            g.fillRect(x, y, size, size);
        }

        if (i == 0 && cell >= 5) {
            g.setColor(COLOR_BG);
            int dot = Math.max(1, cell / 5);
            int ex = x + size / 2 + dirX * (size / 3);
            int ey = y + size / 2 + dirY * (size / 3);
            if (dirX != 0) {
                g.fillRect(ex, ey - size / 4, dot, dot);
                g.fillRect(ex, ey + size / 4, dot, dot);
            } else {
                g.fillRect(ex - size / 4, ey, dot, dot);
                g.fillRect(ex + size / 4, ey, dot, dot);
            }
        }
    }

    private void paintFood(Graphics g) {
        if (foodX < 0 || foodY < 0) {
            return;
        }
        int x = originX + foodX * cell;
        int y = originY + foodY * cell;
        g.setColor(COLOR_FOOD);
        g.fillArc(x + 1, y + 1, cell - 2, cell - 2, 0, 360);
        if (cell >= 6) {
            g.setColor(COLOR_FOOD_SHINE);
            g.fillRect(x + cell / 3, y + cell / 4, Math.max(1, cell / 5),
                    Math.max(1, cell / 5));
        }
    }

    private void paintHud(Graphics g) {
        g.setFont(font);
        int baseline = 2;

        g.setColor(COLOR_DIM);
        g.drawString("SCORE", 4, baseline, Graphics.TOP | Graphics.LEFT);
        int labelW = font.stringWidth("SCORE ");
        g.setColor(COLOR_TEXT);
        g.drawString(Integer.toString(score), 4 + labelW, baseline,
                Graphics.TOP | Graphics.LEFT);

        String bestText = "BEST " + best;
        g.setColor(COLOR_ACCENT);
        g.drawString(bestText, w - 4, baseline, Graphics.TOP | Graphics.RIGHT);

        String level = "L" + (1 + apples / 4);
        g.setColor(COLOR_DIM);
        g.drawString(level, w / 2, baseline, Graphics.TOP | Graphics.HCENTER);
    }

    private void paintPanel(Graphics g, String title, String subtitle) {
        int pw = Math.min(w - 16, 210);
        int ph = font.getHeight() * 2 + 26;
        int px = (w - pw) / 2;
        int py = (h - ph) / 2;

        g.setColor(COLOR_PANEL);
        g.fillRect(px, py, pw, ph);
        g.setColor(COLOR_BODY);
        g.drawRect(px, py, pw - 1, ph - 1);

        g.setFont(font);
        g.setColor(COLOR_ACCENT);
        g.drawString(title, w / 2, py + 8, Graphics.TOP | Graphics.HCENTER);
        g.setColor(COLOR_DIM);
        g.drawString(subtitle, w / 2, py + 8 + font.getHeight() + 4,
                Graphics.TOP | Graphics.HCENTER);
    }

    // ---------------------------------------------------------------- keys

    protected void keyPressed(int keyCode) {
        int action = 0;
        try {
            action = getGameAction(keyCode);
        } catch (Throwable t) {
            action = 0;
        }

        if (action == UP) {
            turn(0, -1);
        } else if (action == DOWN) {
            turn(0, 1);
        } else if (action == LEFT) {
            turn(-1, 0);
        } else if (action == RIGHT) {
            turn(1, 0);
        } else if (action == FIRE || keyCode == KEY_NUM5) {
            confirm();
        } else if (keyCode == KEY_NUM2) {
            turn(0, -1);
        } else if (keyCode == KEY_NUM4) {
            turn(-1, 0);
        } else if (keyCode == KEY_NUM6) {
            turn(1, 0);
        } else if (keyCode == KEY_NUM8) {
            turn(0, 1);
        } else if (keyCode == -6) {
            togglePause();
        } else if (keyCode == -7) {
            midlet.exit();
        }
    }

    private void turn(int dx, int dy) {
        if (state != RUNNING) {
            return;
        }
        if (dx == -dirX && dy == -dirY) {
            return;
        }
        if (dx == dirX && dy == dirY) {
            return;
        }
        nextDirX = dx;
        nextDirY = dy;
    }

    private void confirm() {
        if (state == READY || state == OVER) {
            startGame();
        } else {
            togglePause();
        }
    }

    private void togglePause() {
        if (state == RUNNING) {
            state = PAUSED;
        } else if (state == PAUSED) {
            state = RUNNING;
        }
        repaint();
    }
}
