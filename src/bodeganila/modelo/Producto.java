package bodeganila.modelo;

import bodeganila.excepciones.BodegaException;

import bodeganila.util.Dinero;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Objects;

public abstract sealed class Producto implements Comparable<Producto>
        permits ProductoPorUnidad, ProductoPorPaquete, ProductoPorPeso {

    private final String codigo;
    private String nombre;
    private Categoria categoria;
    private BigDecimal precio;
    private BigDecimal precioCosto;
    private double stock;
    private double stockMinimo;
    private boolean activo = true;

    protected Producto(String codigo, String nombre, Categoria categoria,
            BigDecimal precio, double stock, double stockMinimo) {
        if (codigo == null || codigo.trim().isEmpty()) {
            throw new IllegalArgumentException("El código no puede estar vacío");
        }
        if (!Double.isFinite(stock) || stock < 0 || Math.abs(stock * 1000 - Math.rint(stock * 1000)) > 0.0000001) {
            throw new IllegalArgumentException("El stock no puede ser negativo");
        }
        this.codigo = codigo.trim().toUpperCase();
        setNombre(nombre);
        setCategoria(categoria);
        setPrecio(precio);
        setStockMinimo(stockMinimo);
        this.stock = stock;
    }

    // ###### COMPORTAMIENTO ######
    
    // ###### SUBTOTAL CON UN PRECIO UNITARIO ######
    public abstract BigDecimal calcularSubtotal(double cantidad, BigDecimal precioUnitario);

    public abstract UnidadMedida getUnidadMedida();

    // ###### SUBTOTAL ######
    public final BigDecimal calcularSubtotal(double cantidad) {
        return calcularSubtotal(cantidad, precio);
    }

    // ###### VALIDACION BASE ######
    public void validarCantidad(double cantidad) {
        if (!Double.isFinite(cantidad) || cantidad <= 0 || Math.abs(cantidad * 1000 - Math.rint(cantidad * 1000)) > 0.0000001) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a 0");
        }
    }

    // ###### STOCK ######
    public boolean hayStock(double cantidad) {
        return stock >= cantidad;
    }

    public void aumentarStock(double cantidad) {
        validarCantidad(cantidad);
        stock = redondearStock(stock + cantidad);
    }

    public void descontarStock(double cantidad) throws BodegaException {
        validarCantidad(cantidad);
        if (!hayStock(cantidad)) {
            throw BodegaException.stockInsuficiente(nombre, stock, cantidad);
        }
        stock = redondearStock(stock - cantidad);
    }

    public boolean estaBajoStockMinimo() {
        return stock <= stockMinimo;
    }

    // ###### EVITA ERRORES DE COMA FLOTANTE ######
    private static double redondearStock(double valor) {
        return Math.round(valor * 1000.0) / 1000.0;
    }

    // ###### GANANCIA ######
    
    // ###### GANANCIA POR UNIDAD VENDIDA (null si no se concoe el costo) ######
    public BigDecimal getMargenUnitario() {
        return precioCosto == null ? null : precio.subtract(precioCosto);
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public BigDecimal getPrecioCosto() {
        return precioCosto;
    }

    public double getStock() {
        return stock;
    }

    public double getStockMinimo() {
        return stockMinimo;
    }

    public boolean isActivo() {
        return activo;
    }

    public final void setNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre no puede estar vacío");
        }
        this.nombre = nombre.trim();
    }

    public final void setCategoria(Categoria categoria) {
        if (categoria == null) {
            throw new IllegalArgumentException("La categoría es obligatoria");
        }
        this.categoria = categoria;
    }

    public final void setPrecio(BigDecimal precio) {
        if (precio == null || precio.signum() <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor a 0");
        }
        BigDecimal redondeado = Dinero.redondear(precio);
        if (redondeado.signum() <= 0) {
            throw new IllegalArgumentException("El precio redondeado debe ser mayor a 0");
        }
        this.precio = redondeado;
    }

    public final void setPrecioCosto(BigDecimal precioCosto) {
        if (precioCosto != null && precioCosto.signum() < 0) {
            throw new IllegalArgumentException("El precio de costo no puede ser negativo");
        }
        this.precioCosto = precioCosto == null ? null : Dinero.redondear(precioCosto);
    }

    public final void setStockMinimo(double stockMinimo) {
        if (!Double.isFinite(stockMinimo) || stockMinimo < 0 || Math.abs(stockMinimo * 1000 - Math.rint(stockMinimo * 1000)) > 0.0000001) {
            throw new IllegalArgumentException("El stock mínimo no puede ser negativo");
        }
        if (!getUnidadMedida().admiteDecimales() && stockMinimo != Math.floor(stockMinimo)) {
            throw new IllegalArgumentException("El stock mínimo debe ser entero");
        }
        this.stockMinimo = stockMinimo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    // ###### CANTIDAD COMO TEXTO ######
    public String formatearCantidad(double cantidad) {
        return getUnidadMedida().admiteDecimales()
                ? String.format(Locale.US, "%.3f", cantidad)
                : String.valueOf((long) cantidad);
    }

    /* 
    ######
    Orden: alfabético, por nombre o si empatan por código.
    ###### 
    */ 
    @Override
    public int compareTo(Producto otro) {
        int c = nombre.compareToIgnoreCase(otro.nombre);
        return c != 0 ? c : codigo.compareTo(otro.codigo);
    }

    // ###### EQUALS / HASHCODE
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Producto)) {
            return false;
        }
        return codigo.equals(((Producto) o).codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo);
    }

    @Override
    public String toString() {
        return String.format("[%s] %s (%s) - %s por %s | stock: %s %s",
                codigo, nombre, categoria, Dinero.formatear(precio),
                getUnidadMedida().getAbreviatura(),
                formatearCantidad(stock), getUnidadMedida().getAbreviatura());
    }
}
