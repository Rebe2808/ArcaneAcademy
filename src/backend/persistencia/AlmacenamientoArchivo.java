package backend.persistencia;

import backend.Partida;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;

// CLASE FINAL + CONSTRUCTOR PRIVADO: "final" impide que otra clase herede de ella,
// y el constructor privado impide hacer "new AlmacenamientoArchivo()".
// Es una CLASE UTILITARIA: solo tiene miembros estáticos, se usa así:
// AlmacenamientoArchivo.guardar(...) sin crear objetos.
// ARCHIVOS (persistencia): guarda y carga la Partida en el disco.
public final class AlmacenamientoArchivo {

    // MIEMBROS ESTÁTICOS CONSTANTES: rutas compartidas por toda la clase.
    // Path.of(...) arma la ruta: carpeta del usuario + ".mazmorras-unsa-poo".
    // resolve(...) agrega el nombre del archivo dentro de esa carpeta.
    private static final Path CARPETA = Path.of(System.getProperty("user.home"), ".mazmorras-unsa-poo");
    private static final Path PARTIDA = CARPETA.resolve("partida-v2.dat");

    // Constructor privado: nadie puede instanciar la clase.
    private AlmacenamientoArchivo() { }

    // GUARDAR: recibe la partida ya convertida en bytes.
    // throws IOException: el método declara que puede fallar al escribir
    // (EXCEPCIONES CHECKED: quien lo llame debe usar try/catch o declarar throws).
    public static void guardar(byte[] datos) throws IOException {
        // Decodifica los bytes solo para validarlos y leer los datos del resumen.
        // Si los bytes están corruptos, falla aquí y no se escribe nada.
        Partida p = CodecPartida.decodificar(datos);
        Files.createDirectories(CARPETA); // crea la carpeta si no existe

        // Escritura SEGURA: primero se escribe en un archivo temporal y luego
        // se mueve al definitivo. Así, si el programa se cae a mitad de escritura,
        // no se corrompe la partida anterior.
        Path temporal = CARPETA.resolve("partida-v2.tmp");
        Files.write(temporal, datos);

        // MANEJO DE EXCEPCIONES (try/catch): se intenta un movimiento atómico;
        // si el sistema no lo soporta, se captura AtomicMoveNotSupportedException
        // y se hace un movimiento normal como plan B.
        try { Files.move(temporal, PARTIDA, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
        catch (AtomicMoveNotSupportedException ex) { Files.move(temporal, PARTIDA, StandardCopyOption.REPLACE_EXISTING); }

        // ARCHIVO DE TEXTO: Properties guarda pares clave=valor legibles.
        // Resumen legible para la competencia de archivos de texto. No reemplaza al guardado binario.
        Properties resumen = new Properties();
        resumen.setProperty("checkpoint", "" + p.getCheckpoint());
        resumen.setProperty("puntaje", "" + p.getPuntaje());
        resumen.setProperty("vidas", "" + p.getJugador().getVidas());
        resumen.setProperty("vida", "" + p.getJugador().getHp());

        // TRY-WITH-RESOURCES: el OutputStream se cierra solo al terminar el bloque,
        // aunque ocurra un error (no hace falta llamar a close()).
        try (OutputStream out = Files.newOutputStream(CARPETA.resolve("resumen.properties"))) {
            resumen.store(out, "Resumen de la ultima partida guardada");
        }
    }

    // CARGAR: lee el archivo y lo convierte de nuevo en un objeto Partida.
    public static Partida cargar() throws IOException {
        if (!Files.isRegularFile(PARTIDA)) {
            throw new IOException("Todavia no hay una partida guardada");
        }

        if (Files.size(PARTIDA) > 4_000_000) {
            throw new IOException("Archivo demasiado grande");
        }

        return CodecPartida.decodificar(Files.readAllBytes(PARTIDA));
    }

    // Guarda los diez mejores puntajes, ordenados de menor a mayor.
    public static int[] registrarPuntaje(int puntos) {
        try {
            Files.createDirectories(CARPETA);
            Path archivo = CARPETA.resolve("ranking.txt");

            java.util.List<String> lineas = Files.isRegularFile(archivo)
                    ? Files.readAllLines(archivo)
                    : java.util.List.of();

            int[] puntajes = new int[lineas.size() + 1];
            int cantidad = 0;

            for (String linea : lineas) {
                try {
                    int valor = Integer.parseInt(linea.trim());
                    puntajes[cantidad++] = valor;
                } catch (NumberFormatException ignorada) {
                    // Omite las lineas que no contienen un puntaje.
                }
            }

            puntajes[cantidad++] = puntos;
            puntajes = java.util.Arrays.copyOf(puntajes, cantidad);
            backend.GestorAlgoritmos.ordenamientoSeleccion(puntajes);

            if (puntajes.length > 10) {
                puntajes = java.util.Arrays.copyOfRange(
                        puntajes, puntajes.length - 10, puntajes.length);
            }

            StringBuilder contenido = new StringBuilder();
            for (int puntaje : puntajes) {
                contenido.append(puntaje).append(System.lineSeparator());
            }

            Files.writeString(archivo, contenido.toString());
            return puntajes;
        } catch (IOException ex) {
            return new int[] { puntos };
        }
    }
}
