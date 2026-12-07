package backend;

/** Algoritmos del Tema 01 (busquedas y ordenamientos sobre arreglos). Todos los metodos son estaticos. */
public final class GestorAlgoritmos {
    private GestorAlgoritmos() { }

    /** Busqueda lineal: recorre de inicio a fin. Devuelve la posicion o -1. */
    public static int busquedaLineal(int[] lista, int valor) {
        for (int i = 0; i < lista.length; i++) if (lista[i] == valor) return i;
        return -1;
    }

    /** Busqueda binaria: el arreglo debe estar ordenado de menor a mayor. Devuelve la posicion o -1. */
    public static int busquedaBinaria(int[] arregloOrdenado, int valor) {
        int baja = 0, alta = arregloOrdenado.length - 1;
        while (baja <= alta) {
            int media = baja + (alta - baja) / 2;
            if (arregloOrdenado[media] == valor) return media;
            if (arregloOrdenado[media] < valor) baja = media + 1;
            else alta = media - 1;
        }
        return -1;
    }

    /** Ordenamiento por seleccion (menor a mayor). */
    public static void ordenamientoSeleccion(int[] arreglo) {
        for (int i = 0; i < arreglo.length - 1; i++) {
            int min = i;
            for (int j = i + 1; j < arreglo.length; j++) if (arreglo[j] < arreglo[min]) min = j;
            int temp = arreglo[min]; arreglo[min] = arreglo[i]; arreglo[i] = temp;
        }
    }
}
