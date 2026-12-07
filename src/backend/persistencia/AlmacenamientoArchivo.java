package backend.persistencia;
import backend.Partida;
import java.io.*;
import java.nio.file.*;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import backend.GestorAlgoritmos;

public final class AlmacenamientoArchivo {
    private static final Path CARPETA = Path.of(System.getProperty("user.home"), ".mazmorras-unsa-poo");
    private static final Path PARTIDA = CARPETA.resolve("partida-v2.dat");
    private AlmacenamientoArchivo() { }
    public static void guardar(byte[] datos) throws IOException {
        Partida p = CodecPartida.decodificar(datos);
        Files.createDirectories(CARPETA);
        Path temporal = CARPETA.resolve("partida-v2.tmp");
        Files.write(temporal, datos);
        try { Files.move(temporal, PARTIDA, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
        catch (AtomicMoveNotSupportedException ex) { Files.move(temporal, PARTIDA, StandardCopyOption.REPLACE_EXISTING); }
        // Resumen legible para la competencia de archivos de texto. No reemplaza al guardado binario.
        Properties resumen = new Properties();
        resumen.setProperty("estado", p.toString());
        resumen.setProperty("checkpoint", "" + p.getCheckpoint());
        resumen.setProperty("puntaje", "" + p.getPuntaje());
        resumen.setProperty("vidas", "" + p.getJugador().getVidas());
        resumen.setProperty("vida", "" + p.getJugador().getHp());
        try (OutputStream out = Files.newOutputStream(CARPETA.resolve("resumen.properties"))) {
            resumen.store(out, "Resumen de la ultima partida guardada");
        }
    }
    public static Partida cargar() throws IOException {
        if (!Files.isRegularFile(PARTIDA)) throw new IOException("Todavia no hay una partida guardada");
        if (Files.size(PARTIDA) > 4_000_000) throw new IOException("Archivo demasiado grande");
        return CodecPartida.decodificar(Files.readAllBytes(PARTIDA));
    }

    /**
     * Ranking de mejores puntajes en un archivo de texto (un numero por linea).
     * Usa un arreglo y el ordenamiento por seleccion (Tema 01). Devuelve los puntajes (maximo 10) de menor a mayor.
     */
    public static int[] registrarPuntaje(int puntos) {
        try {
            Files.createDirectories(CARPETA);
            Path archivo = CARPETA.resolve("ranking.txt");
            List<String> lineas = Files.isRegularFile(archivo) ? Files.readAllLines(archivo) : List.of();
            int[] todos = new int[lineas.size() + 1];
            int n = 0;
            for (String linea : lineas) {
                try { todos[n++] = Integer.parseInt(linea.trim()); } catch (NumberFormatException ignorada) { }
            }
            todos[n++] = puntos;
            todos = Arrays.copyOf(todos, n);
            GestorAlgoritmos.ordenamientoSeleccion(todos);
            if (todos.length > 10) todos = Arrays.copyOfRange(todos, todos.length - 10, todos.length);
            StringBuilder sb = new StringBuilder();
            for (int v : todos) sb.append(v).append(System.lineSeparator());
            Files.writeString(archivo, sb.toString());
            return todos;
        } catch (IOException ex) {
            return new int[] { puntos };
        }
    }
}
