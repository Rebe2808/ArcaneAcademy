package frontend.juego;

import java.awt.Rectangle;

public final class LevelExit {
    private final Rectangle bounds; private boolean unlocked;
    public LevelExit(int x, int y, int w, int h) { bounds = new Rectangle(x, y, w, h); }
    public void unlock() { unlocked = true; }
    public boolean unlocked() { return unlocked; }
    public boolean reached(Rectangle actor) { return unlocked && bounds.intersects(actor); }
    public Rectangle bounds() { return new Rectangle(bounds); }
}
