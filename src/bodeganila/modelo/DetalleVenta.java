package bodeganila.modelo;

import java.math.BigDecimal;

public class DetalleVenta {

    private final Producto producto;
    private final double cantidad;
    private final BigDecimal precioAplicado;
    private final BigDecimal costoAplicado;
    private final String nombreAplicado;

    // ###### LINEA NUEVA ######
    public DetalleVenta(Producto producto, double cantidad) {
        this(producto, cantidad, producto.getPrecio());
    }

    // ###### RECONSTRUYE LA LINEA GUARDADA ######
    public DetalleVenta(Producto producto, double cantidad, BigDecimal precioAplicado) {
        producto.validarCantidad(cantidad);
        this.producto = producto;
        this.cantidad = cantidad;
        this.precioAplicado = precioAplicado;
        this.costoAplicado = producto.getPrecioCosto();
        this.nombreAplicado = producto.getNombre();
    }

    // Conserva los datos originales al ampliar una línea.
    private DetalleVenta(DetalleVenta anterior, double cantidad) {
        this.producto = anterior.producto;
        this.cantidad = cantidad;
        this.precioAplicado = anterior.precioAplicado;
        this.costoAplicado = anterior.costoAplicado;
        this.nombreAplicado = anterior.nombreAplicado;
    }

    // ###### DEVUELVE LA CANTIDAD ACUMULADA
    DetalleVenta conCantidadAdicional(double extra) {
        producto.validarCantidad(extra);
        double total = BigDecimal.valueOf(cantidad).add(BigDecimal.valueOf(extra)).doubleValue();
        producto.validarCantidad(total);
        return new DetalleVenta(this, total);
    }

    // ###### CALCULOS ######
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
        return producto.formatearCantidad(cantidad) + " " 
                + producto.getUnidadMedida().getAbreviatura();
    }
}
