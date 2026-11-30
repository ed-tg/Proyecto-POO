package bodeganila.modelo;

import java.math.BigDecimal;

/**
 * Una línea de la venta. Guarda el precio aplicado: si el precio cambia
 * después, no se altera.
 */
public class DetalleVenta {

    private final Producto producto;
    private final double cantidad;
    private final BigDecimal precioAplicado;
    private final BigDecimal costoAplicado;
    private final String nombreAplicado;

    /**
     * Línea nueva: toma el precio actual del producto.
     */
    public DetalleVenta(Producto producto, double cantidad) {
        this(producto, cantidad, producto.getPrecio());
    }

    /**
     * Para reconstruir una línea ya guardada (por ejemplo, desde la base de
     * datos).
     */
    public DetalleVenta(Producto producto, double cantidad, BigDecimal precioAplicado) {
        producto.validarCantidad(cantidad);
        this.producto = producto;
        this.cantidad = cantidad;
        this.precioAplicado = precioAplicado;
        this.costoAplicado = producto.getPrecioCosto();
        this.nombreAplicado = producto.getNombre();
    }

    /**
     * Conserva los datos originales al ampliar una línea.
     */
    private DetalleVenta(DetalleVenta anterior, double cantidad) {
        this.producto = anterior.producto;
        this.cantidad = cantidad;
        this.precioAplicado = anterior.precioAplicado;
        this.costoAplicado = anterior.costoAplicado;
        this.nombreAplicado = anterior.nombreAplicado;
    }

    /**
     * Devuelve una línea nueva con la cantidad acumulada.
     */
    DetalleVenta conCantidadAdicional(double extra) {
        producto.validarCantidad(extra);
        double total = BigDecimal.valueOf(cantidad).add(BigDecimal.valueOf(extra)).doubleValue();
        producto.validarCantidad(total);
        return new DetalleVenta(this, total);
    }

    /**
     * El cálculo lo hace la subclase de Producto (polimorfismo).
     */
    public BigDecimal getSubtotal() {
        return producto.calcularSubtotal(cantidad, precioAplicado);
    }

    public Producto getProducto() {
        return producto;
    }

    public double getCantidad() {
        return cantidad;
    }

    public BigDecimal getPrecioAplicado() {
        return precioAplicado;
    }

    public BigDecimal getCostoAplicado() {
        return costoAplicado;
    }

    public String getNombreAplicado() {
        return nombreAplicado;
    }

    public String getCantidadTexto() {
        return producto.formatearCantidad(cantidad) + " " + producto.getUnidadMedida().getAbreviatura();
    }
}
