package backend;

// COMPOSICIÓN: Partida "tiene un" Jugador (relación "tiene-un", no "es-un").
// El Jugador vive y muere con la Partida: se crea dentro de ella.
// Es la clase que guarda todo el progreso y conecta el modelo con el motor gráfico.
// INTERFAZ: Serializable permite guardar la partida en archivo o base de datos.
public class Partida implements java.io.Serializable {

    // Se subió a 2L porque la estructura de la clase cambió respecto a una versión anterior.
    private static final long serialVersionUID = 2L;

    // COMPOSICIÓN: el jugador se crea aquí mismo con new.
    // "final" = la referencia nunca cambia (siempre es el mismo Jugador),
    // aunque los datos internos del jugador sí se pueden modificar.
    private final Jugador jugador = new Jugador("Kai");

    // COMPOSICION: la partida administra su propio monedero.
    private final Monedero monedero = new Monedero();

    // SET: recuerda los premios entregados para evitar duplicados.
    private final java.util.Set<String> premios =
            new java.util.HashSet<>();

    // Limite por tipo de consumible.
    private static final int MAX_ITEMS_POR_TIPO = 99;

    // ENCAPSULAMIENTO: atributos privados con progreso de la partida.
    private int puntaje, bajas, caidas;
    private int checkpoint;              // índice del último punto de control alcanzado
    private boolean completada;

    // GETTERS (ENCAPSULAMIENTO): solo lectura. No hay setters: el estado
    // solo cambia mediante los métodos de abajo, que tienen sus reglas.
    public Jugador getJugador() { return jugador; }
    public int getPuntaje() { return puntaje; }
    public int getBajas() { return bajas; }
    public int getCaidas() { return caidas; }
    public int getCheckpoint() { return checkpoint; }
    public boolean isCompletada() { return completada; }

    // Solo suma si la cantidad es positiva. Math.addExact lanza una excepción
    // (ArithmeticException) si el int se desborda, en lugar de dar un valor erróneo.
    public void sumarPuntos(int cantidad) { if (cantidad > 0) puntaje = Math.addExact(puntaje, cantidad); }

    // DELEGACIÓN: Partida le pide al Jugador que pierda la vida (jugador.perderVida()).
    public void registrarCaida() { caidas++; jugador.perderVida(); }

    // COLABORACIÓN ENTRE OBJETOS: Partida coordina a Enemigo y Jugador.
    // El enemigo entrega su recompensa al jugador y se suman los puntos.
    // Un enemigo recibe al Jugador como parámetro (asociación).
    public void registrarBaja(Enemigo enemigo) {
        if (enemigo == null || !enemigo.entregarRecompensa(jugador)) {
            return;
        }

        bajas++;
        sumarPuntos(enemigo.getPuntosRecompensa());
    }

    // Solo avanza el checkpoint, nunca retrocede.
    public void guardarCheckpoint(int indice) { if (indice > checkpoint) checkpoint = indice; }
    public void completar() { completada = true; }

    // "Game over": reinicia el progreso de la partida y delega el reinicio
    // del jugador a su propio método. La experiencia se conserva.
    public void reiniciarIntento() {
        jugador.reiniciarIntento();
        puntaje = 0; bajas = 0; caidas = 0; checkpoint = 0;
    }

        public Monedero getMonedero() {
        return monedero;
    }

    public boolean tienePremio(String identificador) {
        return identificador != null
                && premios.contains(identificador.trim());
    }

    // Cada moneda o recompensa del escenario se entrega una sola vez.
    public boolean premiar(String identificador, int cantidad) {
        if (identificador == null || identificador.isBlank()
                || cantidad <= 0) {
            return false;
        }

        String clave = identificador.trim();

        if (premios.contains(clave)) {
            return false;
        }

        monedero.sumar(cantidad);
        premios.add(clave);
        return true;
    }

    public int precio(TipoItem tipo) {
        if (tipo == null) {
            throw new IllegalArgumentException("Selecciona un objeto");
        }

        switch (tipo) {
            case CAFE:
                return 15;
            case ENERGIZANTE:
                return 20;
            case POCION_VIDA:
                return 25;
            case POCION_MANA:
                return 30;
            default:
                throw new IllegalArgumentException("Objeto desconocido");
        }
    }

    // Comprueba capacidad y saldo antes de entregar el objeto.
    public boolean comprar(TipoItem tipo) {
        if (tipo == null || completada || !jugador.estaVivo()) {
            return false;
        }

        Inventario inventario = jugador.getInventario();

        if (inventario.cantidad(tipo) >= MAX_ITEMS_POR_TIPO) {
            return false;
        }

        if (!monedero.gastar(precio(tipo))) {
            return false;
        }

        inventario.agregar(tipo, 1);
        return true;
    }
}
