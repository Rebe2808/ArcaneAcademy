package frontend.juego;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Estado de entrada desacoplado del modelo Jugador del backend (teclado y ratón). */
public final class PlayerController {
    private final Map<String, Boolean> state = new HashMap<>();
    private final Set<String> pressed = new HashSet<>();
    /** Posición del ratón en coordenadas de pantalla del panel y marca de actividad reciente. */
    public volatile int mouseX, mouseY; public volatile long mouseMoved;

    public synchronized void set(String action, boolean down) {
        if (down && !state.getOrDefault(action, false)) pressed.add(action);
        state.put(action, down);
    }
    public synchronized boolean down(String action) { return state.getOrDefault(action, false); }
    /** Verdadero solo en el primer frame tras pulsar la tecla. */
    public synchronized boolean pressed(String action) { return pressed.contains(action); }
    public synchronized void endFrame() { pressed.clear(); }
    public synchronized void clear() { state.clear(); pressed.clear(); }
}
