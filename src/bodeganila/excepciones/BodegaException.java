package bodeganila.excepciones;

import bodeganila.util.Dinero;
import java.math.BigDecimal;
import java.util.Locale;

// MANEJO DE ERRORES DEL NEGOCIO
public class BodegaException extends Exception {

    public BodegaException(String mensaje) {
        super(mensaje);
    }

    public static BodegaException productoDuplicado(String codigo) {
        return new BodegaException("Ya existe un producto con el código " + codigo);
    }

    public static BodegaException productoNoEncontrado(String codigo) {
        return new BodegaException("No existe un producto activo con el código " + codigo);
    }

    public static BodegaException stockInsuficiente(String nombre, double disponible, double solicitado) {
        return new BodegaException("Stock insuficiente de " + nombre + 
                ": hay " + cantidad(disponible)
                + ", se pidieron " + cantidad(solicitado));
    }

    public static BodegaException ventaVacia() {
        return new BodegaException("No se puede cobrar una venta sin productos");
    }

    public static BodegaException pagoInsuficiente(BigDecimal total, BigDecimal recibido) {
        return new BodegaException("Pago insuficiente: total " + Dinero.formatear(total) 
                + ", recibido " + Dinero.formatear(recibido) + 
                ", faltan " + Dinero.formatear(total.subtract(recibido)));
    }

    private static String cantidad(double valor) {
        return valor == Math.floor(valor) ? String.valueOf((long) valor)
                : String.format(Locale.US, "%.3f", valor);
    }
}
