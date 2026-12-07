package backend.persistencia;

import backend.Partida;
import java.io.*;

// CLASE FINAL + CONSTRUCTOR PRIVADO: clase utilitaria (solo métodos estáticos).
// No se puede heredar ni instanciar; se usa así: CodecPartida.codificar(partida).
// Su trabajo es convertir una Partida en bytes (codificar) y bytes en Partida (decodificar).
// SERIALIZACIÓN: aquí se usa lo que habilita "implements Serializable" en Partida,
// Jugador y EntidadJuego.
public final class CodecPartida {

    private CodecPartida() { }

    // CODIFICAR (serializar): Partida -> arreglo de bytes.
    // Valida antes de guardar: la partida no puede ser null, el jugador debe
    // estar vivo y la partida no debe estar completada.
    // throw new IOException(...): lanza una excepción con mensaje para la interfaz.
    public static byte[] codificar(Partida partida) throws IOException {
        if (partida == null || !partida.getJugador().estaVivo() || partida.isCompletada())
            throw new IOException("Guarda una partida activa con el jugador vivo.");

        // ByteArrayOutputStream: "archivo en memoria" donde se acumulan los bytes.
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        // TRY-WITH-RESOURCES: ObjectOutputStream se cierra solo al terminar.
        // ObjectOutputStream convierte objetos Java en bytes (SERIALIZACIÓN).
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            // writeInt(1): escribe un número de versión del formato al inicio.
            // writeObject: serializa la Partida completa, incluyendo el Jugador
            // que contiene (COMPOSICIÓN) y su historial.
            out.writeInt(1); out.writeObject(partida);
        }
        return bytes.toByteArray();
    }

    // DECODIFICAR (deserializar): arreglo de bytes -> Partida.
    public static Partida decodificar(byte[] datos) throws IOException {
        // Validación de entrada: rechaza null o archivos mayores a ~4 MB.
        if (datos == null || datos.length > 4_000_000) throw new IOException("Archivo demasiado grande o vacio");

        // ObjectInputStream reconstruye los objetos desde los bytes (DESERIALIZACIÓN).
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(datos))) {

            // SEGURIDAD: filtro que limita profundidad, referencias, tamaño de arreglos
            // y bytes, y solo permite clases de backend.*, java.util.* y java.lang.*
            // ("!*" bloquea todo lo demás). Evita que un archivo manipulado
            // cree objetos peligrosos al deserializar.
            in.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                "maxdepth=32;maxrefs=20000;maxarray=10000;maxbytes=4000000;backend.*;java.util.*;java.lang.*;!*"));

            // Lee primero la versión y la compara con la que escribió codificar().
            if (in.readInt() != 1) throw new IOException("Version de guardado incompatible");
            Object objeto = in.readObject();

            // instanceof: verifica el tipo real del objeto antes de convertirlo.
            // (Partida)objeto es un CASTING (conversión de tipo de Object a Partida).
            if (!(objeto instanceof Partida)) throw new IOException("No es una partida");
            Partida p = (Partida)objeto;

            // Valida que el estado cargado tenga sentido.
            if (!p.getJugador().estaVivo() || p.isCompletada())
                throw new IOException("Estado de partida invalido");

            return p;
        } catch (ClassNotFoundException ex) {
            throw new IOException("Clases incompatibles", ex);
        }
    }
}
