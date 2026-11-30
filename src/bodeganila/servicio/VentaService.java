package bodeganila.servicio;

import bodeganila.excepciones.*;
import bodeganila.modelo.*;
import bodeganila.pago.MetodoPago;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

// ###### PROCESO DE VENTA ###### 
public class VentaService {

    private final Inventario inventario;
    private final List<Venta> ventas = new ArrayList<>();
    private Venta ventaActual;
    private int siguienteNumero = 1;

    public VentaService(Inventario inventario) {
        this.inventario = inventario;
    }

    // ###### ABRE UNA VENTA SI NO HAY OTRA EN CURSO ######
    public Venta iniciarVenta() {
        if (ventaActual != null) {
            throw new IllegalStateException("Ya hay una venta en curso");
        }
        ventaActual = new Venta(siguienteNumero);
        return ventaActual;
    }

    /* 
    ###### 
    VALIDA LA EXISTENCIA Y STOCK (incluye lo que ya está en la venta) 
    ######
    */
    public void agregarProducto(String codigo, double cantidad)
            throws BodegaException {
        exigirVentaActual();
        Producto producto = inventario.buscarPorCodigo(codigo);
        producto.validarCantidad(cantidad);
        double total = java.math.BigDecimal.valueOf(ventaActual.getCantidadDe(producto))
                .add(java.math.BigDecimal.valueOf(cantidad)).doubleValue();
        if (!producto.hayStock(total)) {
            throw BodegaException.stockInsuficiente(producto.getNombre(), producto.getStock(), total);
        }
        ventaActual.agregarDetalle(producto, cantidad);
    }

    public void quitarProducto(String codigo) {
        exigirVentaActual();
        ventaActual.quitarDetalle(codigo);
    }

    /*
    ######
    ORDEN DE PASOS: 
        PASO 1: verifica el stock de todas las líneas, sin modificarlo 
        PASO 2: cobra (si elpago falla, no se toca nada) 
        PASO 3: recién entonces descuenta el stock
    ######
    */
    public Venta finalizarVenta(MetodoPago metodo)
            throws BodegaException {
        exigirVentaActual();
        if (ventaActual.estaVacia()) {
            throw BodegaException.ventaVacia();
        }
        for (DetalleVenta d : ventaActual.getDetalles()) {
            inventario.verificarStock(d.getProducto().getCodigo(), d.getCantidad());
        }
        ventaActual.completar(metodo);
        for (DetalleVenta d : ventaActual.getDetalles()) {
            inventario.descontarPorVenta(d.getProducto().getCodigo(), d.getCantidad(), ventaActual.getNumero());
        }
        Venta terminada = ventaActual;
        ventas.add(terminada);
        siguienteNumero++;
        ventaActual = null;
        return terminada;
    }

    // ###### DESCARTA VENTA EN CURSO, STOCK SE MANTIENE ######
    public void cancelarVenta() {
        ventaActual = null;
    }

    // ###### ANULAR VENTA COMPLETADA Y DEVUELVE EL STOCK ######
    public void anularVenta(int numero) throws BodegaException {
        Venta venta = buscarVenta(numero);
        venta.anular();
        for (DetalleVenta d : venta.getDetalles()) {
            inventario.devolverPorAnulacion(d.getProducto().getCodigo(), d.getCantidad(), numero);
        }
    }

    public Venta buscarVenta(int numero) {
        for (Venta v : ventas) {
            if (v.getNumero() == numero) {
                return v;
            }
        }
        throw new IllegalArgumentException("No existe la venta N° " + numero);
    }

    // ###### ULTIMA VENTA ######
    public Optional<Venta> getUltimaVenta() {
        return ventas.isEmpty() ? Optional.empty() : Optional.of(ventas.getLast());
    }

    // ###### VENTAS RECIENTES ######
    public List<Venta> getVentasRecientes() {
        return Collections.unmodifiableList(ventas.reversed());
    }

    public Venta getVentaActual() {
        return ventaActual;
    }

    public List<Venta> getVentas() {
        return Collections.unmodifiableList(ventas);
    }

    private void exigirVentaActual() {
        if (ventaActual == null) {
            throw new IllegalStateException("No hay una venta en curso");
        }
    }
}
