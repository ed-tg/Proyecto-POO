package bodeganila.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;

/*
######
USO DE COMODINES Y RESTRICCIONES
######
*/
public final class Colecciones {

    private Colecciones() {
    }

    // ###### ELEMENTOS QUE CUMPLEN UNA CONDICION ESPECIICA
    public static <T> List<T> filtrar(Iterable<? extends T> origen, Predicate<? super T> condicion) {
        List<T> resultado = new ArrayList<>();
        for (T elemento : origen) {
            if (condicion.test(elemento)) {
                resultado.add(elemento);
            }
        }
        return resultado;
    }

    // ###### ELEMENTO MAYOR ######
    public static <T> Optional<T> maximoPor(Iterable<? extends T> origen, Comparator<? super T> comparador) {
        T mejor = null;
        boolean hay = false;
        for (T elemento : origen) {
            if (!hay || comparador.compare(elemento, mejor) > 0) {
                mejor = elemento;
                hay = true;
            }
        }
        return hay ? Optional.of(mejor) : Optional.empty();
    }

    // ###### AGRUPACION POR CLAVE ######
    public static <T, K extends Comparable<? super K>> Map<K, List<T>> agrupar(
            Iterable<? extends T> origen, Function<? super T, ? extends K> clasificador) {
        Map<K, List<T>> grupos = new TreeMap<>();
        for (T elemento : origen) {
            grupos.computeIfAbsent(clasificador.apply(elemento), k -> new ArrayList<>()).add(elemento);
        }
        return grupos;
    }

    /*
    ######
    BUSQUEDA BINARIA (lista previamente ordenada)
    RETORNA LA POSICION DEL ELEMENTO SI EXISTE
    ######
    */
    public static <T, K extends Comparable<? super K>> int buscarBinario(
            List<? extends T> ordenada, K clave, Function<? super T, ? extends K> extractor) {
        int bajo = 0;
        int alto = ordenada.size() - 1;
        while (bajo <= alto) {
            int medio = (bajo + alto) >>> 1;
            int cmp = extractor.apply(ordenada.get(medio)).compareTo(clave);
            if (cmp < 0) {
                bajo = medio + 1;
            } else if (cmp > 0) {
                alto = medio - 1;
            } else {
                return medio;
            }
        }
        return -(bajo + 1);
    }
}
