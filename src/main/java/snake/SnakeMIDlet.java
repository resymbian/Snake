package snake;

import javax.microedition.lcdui.Display;
import javax.microedition.midlet.MIDlet;

/**
 * Snake, standalone. No menus, no other games: the MIDlet goes straight
 * into the game canvas.
 */
public class SnakeMIDlet extends MIDlet {

    private SnakeCanvas canvas;

    public void startApp() {
        if (canvas == null) {
            canvas = new SnakeCanvas(this);
        }
        Display.getDisplay(this).setCurrent(canvas);
        canvas.onResume();
    }

    public void pauseApp() {
        if (canvas != null) {
            canvas.onPause();
        }
    }

    public void destroyApp(boolean unconditional) {
        if (canvas != null) {
            canvas.onDestroy();
        }
    }

    /** Called by the right soft key: shut the app down cleanly. */
    void exit() {
        destroyApp(true);
        notifyDestroyed();
    }
}
