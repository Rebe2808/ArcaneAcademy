package frontend;

import backend.Partida;
import backend.persistencia.AlmacenamientoArchivo;
import backend.persistencia.CodecPartida;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.concurrent.Callable;

public class VentanaPrincipal extends JFrame {

    private Partida partida;
    private PanelJuego nivelActual;
    private boolean ocupada;

    public VentanaPrincipal() {
        Recursos.verificarSprites();

        setTitle("Mazmorras UNSA");
        setSize(1200, 740);
        setMinimumSize(new Dimension(1024, 680));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (ocupada) {
                    aviso("Espera a que termine el guardado o la carga.");
                    return;
                }

                Musica.detenerMusica();

                if (nivelActual != null) {
                    nivelActual.detener();
                }

                dispose();
                System.exit(0);
            }
        });

        JMenuBar barra = new JMenuBar();
        JMenu sesion = new JMenu("Sesion");

        barra.add(sesion);
        agregar(sesion, "Guardar archivo", this::guardar);
        agregar(sesion, "Cargar archivo", this::cargar);

        setJMenuBar(barra);
        mostrarMenuPrincipal();
    }

    private void agregar(JMenu menu, String texto, Runnable accion) {
        JMenuItem item = new JMenuItem(texto);
        item.addActionListener(e -> accion.run());
        menu.add(item);
    }

    private void aviso(String texto) {
        JOptionPane.showMessageDialog(this, texto);
    }

    private boolean desdeMenu() {
        if (ocupada) {
            aviso("Hay una operacion en curso.");
            return false;
        }

        if (!(getContentPane() instanceof MenuPrincipalPanel)) {
            aviso("Vuelve al menu para guardar o cargar.");
            return false;
        }

        return true;
    }

    public Partida getPartida() {
        if (partida == null) {
            throw new IllegalStateException("No hay partida activa");
        }

        return partida;
    }

    public boolean tienePartida() {
        return partida != null && !partida.isCompletada();
    }

    private void mostrar(JPanel panel) {
        setContentPane(panel);
        revalidate();
        repaint();

        setTitle(
                "Mazmorras UNSA"
                        + (partida == null
                        ? ""
                        : " | Puntaje: " + partida.getPuntaje())
        );

        if (panel instanceof NivelPanel) {
            Musica.reproducirMusica(
                    "audio/nivel3-hold-on-tight-instrumental.wav"
            );
        } else {
            Musica.detenerMusica();
        }

        SwingUtilities.invokeLater(panel::requestFocusInWindow);
    }

    public void mostrarMenuPrincipal() {
        mostrar(new MenuPrincipalPanel(this));
    }

    public void nuevaPartida() {
        if (ocupada) {
            return;
        }

        if (nivelActual != null) {
            nivelActual.detener();
        }

        partida = new Partida();
        mostrarNivel();
    }

    /**
     * El juego utiliza un solo nivel: la Torre Industrial.
     */
    public void mostrarNivel() {
        if (partida == null) {
            partida = new Partida();
        }

        if (nivelActual != null) {
            nivelActual.detener();
        }

        nivelActual = new NivelPanel(this, partida);
        mostrar(nivelActual);
    }

    public void continuarPartida() {
        if (!ocupada && tienePartida() && nivelActual != null) {
            mostrar(nivelActual);
        }
    }

    private void guardar() {
        if (!desdeMenu()) {
            return;
        }

        if (!tienePartida()) {
            aviso("No hay partida activa para guardar.");
            return;
        }

        try {
            // Captura el modelo antes de escribir en segundo plano.
            byte[] datos = CodecPartida.codificar(partida);

            ejecutar(() -> {
                AlmacenamientoArchivo.guardar(datos);
                return null;
            }, "Partida guardada en archivo.");

        } catch (Exception ex) {
            aviso(ex.getMessage());
        }
    }

    private void cargar() {
        if (!desdeMenu()) {
            return;
        }

        if (tienePartida()) {
            int respuesta = JOptionPane.showConfirmDialog(
                    this,
                    "Cargar reemplazara la sesion actual. ¿Continuar?",
                    "Cargar",
                    JOptionPane.YES_NO_OPTION
            );

            if (respuesta != JOptionPane.YES_OPTION) {
                return;
            }
        }

        ejecutar(
                () -> AlmacenamientoArchivo.cargar(),
                "Partida cargada."
        );
    }

    private void ejecutar(Callable<Partida> tarea, String mensaje) {
        ocupada = true;

        new SwingWorker<Partida, Void>() {
            @Override
            protected Partida doInBackground() throws Exception {
                return tarea.call();
            }

            @Override
            protected void done() {
                try {
                    Partida leida = get();

                    if (leida != null) {
                        if (nivelActual != null) {
                            nivelActual.detener();
                        }

                        partida = leida;
                        nivelActual = new NivelPanel(
                                VentanaPrincipal.this,
                                partida
                        );

                        mostrar(nivelActual);
                    } else {
                        aviso(mensaje);
                    }

                } catch (Exception ex) {
                    Throwable causa = ex.getCause() == null
                            ? ex
                            : ex.getCause();

                    aviso(
                            "No se completo la operacion: "
                                    + causa.getMessage()
                    );

                } finally {
                    ocupada = false;
                }
            }
        }.execute();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(
                () -> new VentanaPrincipal().setVisible(true)
        );
    }
}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new VentanaPrincipal().setVisible(true));
    }
}
