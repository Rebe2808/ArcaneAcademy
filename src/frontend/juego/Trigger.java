package frontend.juego;

import java.awt.Rectangle;

/** Zona del mapa que muestra un cartel de zona o una pista de control la primera vez que se entra. */
public final class Trigger {
    public enum Kind { ZONE, HINT }
    public final Kind kind; public final Rectangle area; public final String text; public boolean used;
    public Trigger(Kind k, int x, int y, int w, int h, String text) { kind = k; area = new Rectangle(x, y, w, h); this.text = text; }
}
