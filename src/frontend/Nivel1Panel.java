package frontend;

import backend.Partida;
import frontend.juego.MundoJuego;
import frontend.juego.PlayerController;
import frontend.juego.Sfx;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/**
 * Pantalla del nivel unico.
 * Conecta los controles, el motor del juego y el dibujo.
 */
public final class NivelPanel extends PanelJuego {

    private static final long STEP_NS = 1_000_000_000L / 60;

    private final VentanaPrincipal ventana;
    private final Partida partida;
    private final MundoJuego world;
    private final PlayerController controls = new PlayerController();
    private final Timer loop;
    private final Scene scene = new Scene();

    private boolean paused;
    private long last;
    private long acc;
    private boolean completado;

    public NivelPanel(VentanaPrincipal ventana, Partida partida) {
        this.ventana = ventana;
        this.partida = partida;
        this.world = new MundoJuego(partida);

        setLayout(new BorderLayout());
        add(scene, BorderLayout.CENTER);

        bindKeys();
        bindMouse();

        last = System.nanoTime();
        loop = temporizador(8, e -> tick());
        loop.start();
    }

    public MundoJuego mundo() {
        return world;
    }

    private void tick() {
        long now = System.nanoTime();
        long dt = Math.min(now - last, 100_000_000L);
        last = now;

        if (!paused) {
            acc += dt;
            int n = 0;

            while (acc >= STEP_NS && n < 4) {
                world.update(controls);
                acc -= STEP_NS;
                n++;
            }

            if (n == 4) {
                acc = 0;
            }
        } else {
            acc = 0;
        }

        world.crosshair =
                System.currentTimeMillis() - controls.mouseMoved < 2500;

        scene.repaint();
    }

    private void bindKeys() {
        hold(KeyEvent.VK_A, "left");
        hold(KeyEvent.VK_LEFT, "left");

        hold(KeyEvent.VK_D, "right");
        hold(KeyEvent.VK_RIGHT, "right");

        hold(KeyEvent.VK_W, "up");
        hold(KeyEvent.VK_UP, "up");

        hold(KeyEvent.VK_S, "down");
        hold(KeyEvent.VK_DOWN, "down");

        hold(KeyEvent.VK_SPACE, "jump");

        hold(KeyEvent.VK_J, "fire");
        hold(KeyEvent.VK_Z, "fire");

        hold(KeyEvent.VK_I, "aimUp");

        hold(KeyEvent.VK_K, "grenade");
        hold(KeyEvent.VK_X, "grenade");

        hold(KeyEvent.VK_L, "melee");
        hold(KeyEvent.VK_C, "melee");

        hold(KeyEvent.VK_E, "interact");

        once(KeyEvent.VK_P, () -> {
            paused = !paused;
            world.setPaused(paused);
            controls.clear();
        });

        once(KeyEvent.VK_M, () -> Sfx.enabled = !Sfx.enabled);
        once(KeyEvent.VK_ENTER, this::confirmar);
        once(KeyEvent.VK_ESCAPE, this::salir);
    }

    private void hold(int key, String action) {
        String down = action + "-down-" + key;
        String up = action + "-up-" + key;

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(key, 0, false),
                down
        );

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(key, 0, true),
                up
        );

        getActionMap().put(down, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                controls.set(action, true);
            }
        });

        getActionMap().put(up, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                controls.set(action, false);
            }
        });
    }

    private void once(int key, Runnable accion) {
        String id = "once-" + key;

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(key, 0, false),
                id
        );

        getActionMap().put(id, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                accion.run();
            }
        });
    }

    private void bindMouse() {
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                track(e);

                String action = SwingUtilities.isRightMouseButton(e)
                        ? "mouseGrenade"
                        : "mouseFire";

                controls.set(action, true);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                track(e);

                String action = SwingUtilities.isRightMouseButton(e)
                        ? "mouseGrenade"
                        : "mouseFire";

                controls.set(action, false);
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                track(e);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                track(e);
            }

            private void track(MouseEvent e) {
                controls.mouseX = e.getX();
                controls.mouseY = e.getY();
                controls.mouseMoved = System.currentTimeMillis();
            }
        };

        scene.addMouseListener(mouse);
        scene.addMouseMotionListener(mouse);
    }

    private void confirmar() {
        if (world.isGameOver()) {
            world.reset();
            controls.clear();
        } else if (world.isComplete() && !completado) {
            completado = true;
            completar();
        }
    }

    private void completar() {
        partida.completar();
        detener();

        if (ventana != null) {
            ventana.mostrarMenuPrincipal();
        }
    }

    private void salir() {
        if (ventana != null) {
            ventana.mostrarMenuPrincipal();
        }
    }

    @Override
    public void addNotify() {
        controls.clear();
        last = System.nanoTime();
        acc = 0;
        super.addNotify();
    }

    @Override
    public void detener() {
        if (loop != null) {
            loop.stop();
        }

        super.detener();
    }

    private final class Scene extends JPanel {
        Scene() {
            setBackground(new Color(12, 16, 28));
            setFocusable(false);
            setDoubleBuffered(true);
        }

        @Override
        protected void paintComponent(Graphics raw) {
            super.paintComponent(raw);

            Graphics2D g = (Graphics2D) raw.create();
            world.render(g, getWidth(), getHeight());
            g.dispose();
        }
    }
}
