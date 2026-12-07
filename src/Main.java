import javax.swing.SwingUtilities;
import frontend.VentanaPrincipal;

// CLASE FINAL + CONSTRUCTOR PRIVADO: nadie puede heredar de Main ni hacer "new Main()".
// Solo sirve para contener el método main, que es el punto de entrada del programa.
// Está en el paquete por defecto (sin "package"), por eso importa frontend.VentanaPrincipal.
public final class Main {

    // Constructor privado: impide instanciar la clase.
    private Main() {
    }

    // MÉTODO ESTÁTICO main: Java lo ejecuta al iniciar, sin crear ningún objeto.
    // "String[] args" es un arreglo con los argumentos de la línea de comandos.
    public static void main(String[] args) {

        // SwingUtilities.invokeLater: ejecuta el código dentro del hilo de Swing
        // (Event Dispatch Thread), que es donde se debe crear toda interfaz gráfica.
        // La expresión "() -> { ... }" es una EXPRESIÓN LAMBDA (un Runnable).
        SwingUtilities.invokeLater(() -> {

            // MANEJO DE EXCEPCIONES (try/catch): si faltan recursos del juego,
            // VentanaPrincipal lanza IllegalStateException (excepción no checked).
            try {
                // CREACIÓN DE OBJETOS: new crea la ventana principal del juego.
                // Aquí empieza toda la parte gráfica (frontend).
                VentanaPrincipal ventana = new VentanaPrincipal();
                ventana.setVisible(true);   // muestra la ventana
            } catch (IllegalStateException ex) {
                // printStackTrace imprime el error en consola (útil para depurar).
                ex.printStackTrace();
                // Muestra al usuario un cuadro de diálogo con el mensaje de la excepción.
                // ex.getMessage() devuelve el texto con que se lanzó el error.
                javax.swing.JOptionPane.showMessageDialog(null, ex.getMessage(),
                        "Recursos del juego incompletos", javax.swing.JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
