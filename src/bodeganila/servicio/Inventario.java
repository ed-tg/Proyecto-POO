package bodeganila.servicio;

import bodeganila.excepciones.BodegaException;

import bodeganila.modelo.*;
import bodeganila.util.Colecciones;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public class Inventario implements Iterable<Producto> {

    private final Repositorio<Producto> repositorio = new Repositorio<>();
    private final List<MovimientoInventario> historial = new ArrayList<>();

    @Override
    public Iterator<Producto> iterator() {
        return repositorio.iterator();
    }

    // ###### ALTAS Y BAJAS ######
    public void agregarProducto(Producto p) throws BodegaException {
        repositorio.agregar(p);
        if (p.getStock() > 0) {
            registrar(p, TipoMovimiento.ENTRADA, p.getStock(), "Stock inicial");
        }
    }

    // ###### ELIMINACION LOGICA ######
    public void darDeBaja(String codigo) throws BodegaException {
        buscarPorCodigo(codigo).setActivo(false);
    }

    /*
    ######
    ELIMINACION DEFINTIVA:
        los productos dados de baja que nunca se vendieron.
    ######
     */
    public int eliminarBajasSinVentas() {
        int eliminados = 0;
        Iterator<Producto> it = repositorio.iterator();
        while (it.hasNext()) {
            Producto p = it.next();
            if (!p.isActivo() && !fueVendido(p)) {
                it.remove();
                eliminados++;
            }
        }
        return eliminados;
    }

    private boolean fueVendido(Producto p) {
        for (MovimientoInventario m : historial) {
            if (m.getTipo() == TipoMovimiento.SALIDA_VENTA && m.getProducto().equals(p)) {
                return true;
            }
        }
        return false;
    }

    // ###### BUSQUEDAS ######
    // ###### PRODUCTOS ACTIVOS ######
    public Producto buscarPorCodigo(String codigo) throws BodegaException {
        Producto p = obtener(codigo);
        if (!p.isActivo()) {
            throw BodegaException.productoNoEncontrado(codigo);
        }
        return p;
    }

    public List<Producto> buscarPorNombre(String texto) {
        String t = texto.trim().toLowerCase();
        return Colecciones.filtrar(this, p -> p.isActivo() && p.getNombre().toLowerCase().contains(t));
    }

    public List<Producto> buscarPorCategoria(Categoria categoria) {
        return Colecciones.filtrar(this, p -> p.isActivo() && p.getCategoria() == categoria);
    }

    // ###### BUSQUEDA BINARIA POR CODIGO ######
    public Optional<Producto> buscarBinarioPorCodigo(String codigo) {
        List<Producto> ordenada = listarOrdenado(ComparadoresProducto.POR_CODIGO);
        int posicion = Colecciones.buscarBinario(ordenada, codigo.trim().toUpperCase(), Producto::getCodigo);
        return posicion >= 0 ? Optional.of(ordenada.get(posicion)) : Optional.empty();
    }

    // ###### LISTADOS ######
    public List<Producto> listarActivos() {
        return Colecciones.filtrar(this, Producto::isActivo);
    }

    public List<Producto> listarStockBajo() {
        return Colecciones.filtrar(this, p -> p.isActivo() && p.estaBajoStockMinimo());
    }

    public List<Producto> listarOrdenado(Comparator<? super Producto> criterio) {
        List<Producto> lista = new ArrayList<>(listarActivos());
        lista.sort(criterio);
        return lista;
    }

    // ###### PRODUCTOS ACTIVOS AGRUPADOS POR CATEGORIAS ######
    public Map<Categoria, List<Producto>> agruparPorCategoria() {
        return Colecciones.agrupar(listarActivos(), Producto::getCategoria);
    }

    // ###### CATEGORIAS CON ALMENOS UNA UNIDAD ######
    public Set<Categoria> categoriasConStock() {
        Set<Categoria> categorias = EnumSet.noneOf(Categoria.class);
        for (Producto p : this) {
            if (p.isActivo() && p.getStock() > 0) {
                categorias.add(p.getCategoria());
            }
        }
        return categorias;
    }

    public Optional<Producto> productoMasCaro() {
        return Colecciones.maximoPor(listarActivos(), ComparadoresProducto.POR_PRECIO);
    }

    // ###### ULTIMO PRODUCTO ACTIVO ES EL QUE SE ACABA DE REGISTRAR ######
    public Optional<Producto> ultimoProductoRegistrado() {
        List<Producto> activos = listarActivos();
        return activos.isEmpty() ? Optional.empty() : Optional.of(activos.getLast());
    }

    // ###### MOVIMIENTOS DE STOCK ######
    public void reponer(String codigo, double cantidad, String motivo) throws BodegaException {
        Producto p = buscarPorCodigo(codigo);
        p.aumentarStock(cantidad);
        registrar(p, TipoMovimiento.ENTRADA, cantidad, motivo);
    }

    // ###### AJUSTE: VENCIMIENTO, ROTURA (descuenta) ######
    public void registrarAjuste(String codigo, double cantidad, String motivo)
            throws BodegaException {
        Producto p = buscarPorCodigo(codigo);
        p.descontarStock(cantidad);
        registrar(p, TipoMovimiento.AJUSTE, cantidad, motivo);
    }

    // ###### VERIFICAR STOCK SIN MODIFICAR ######
    public void verificarStock(String codigo, double cantidad)
            throws BodegaException {
        Producto p = buscarPorCodigo(codigo);
        p.validarCantidad(cantidad);
        if (!p.hayStock(cantidad)) {
            throw BodegaException.stockInsuficiente(p.getNombre(), p.getStock(), cantidad);
        }
    }

    public void descontarPorVenta(String codigo, double cantidad, int numeroVenta)
            throws BodegaException {
        Producto p = obtener(codigo);
        p.descontarStock(cantidad);
        registrar(p, TipoMovimiento.SALIDA_VENTA, cantidad, "Venta #" + numeroVenta);
    }

    public void devolverPorAnulacion(String codigo, double cantidad, int numeroVenta)
            throws BodegaException {
        Producto p = obtener(codigo);
        p.aumentarStock(cantidad);
        registrar(p, TipoMovimiento.DEVOLUCION, cantidad, "Anulación de venta #" + numeroVenta);
    }

    // ###### VALORES ######
    // ###### VALOR DEL STOCK ACTUAL TOTAL (COSTO)
    public BigDecimal calcularValorInventario() {
        BigDecimal total = BigDecimal.ZERO;
        for (Producto p : this) {
            if (p.isActivo() && p.getPrecioCosto() != null) {
                total = total.add(p.getPrecioCosto().multiply(BigDecimal.valueOf(p.getStock())));
            }
        }
        return total;
    }

    // ###### PRECIO VENTA ######
    public BigDecimal calcularValorDeVenta() {
        return sumarPrecioVenta(listarActivos());
    }

    // ###### ACEPTA LISTAS DE CUALQUIER TIPO, SIN RESTRICCION ######
    private static BigDecimal sumarPrecioVenta(Collection<? extends Producto> productos) {
        BigDecimal total = BigDecimal.ZERO;
        for (Producto p : productos) {
            total = total.add(p.getPrecio().multiply(BigDecimal.valueOf(p.getStock())));
        }
        return total;
    }

    // ###### HISTORIAL ######
    public List<MovimientoInventario> getHistorial() {
        return Collections.unmodifiableList(historial);
    }

    public List<MovimientoInventario> getHistorialDe(String codigo) {
        return Colecciones.filtrar(historial, m -> m.getProducto().getCodigo().equalsIgnoreCase(codigo.trim()));
    }

    public List<MovimientoInventario> getHistorialDelDia(LocalDate fecha) {
        return Colecciones.filtrar(historial, m -> m.getFecha().toLocalDate().equals(fecha));
    }

    public Optional<MovimientoInventario> getUltimoMovimiento() {
        return historial.isEmpty() ? Optional.empty() : Optional.of(historial.getLast());
    }

    // ###### MOVIMIENTOS RECIENTES ######
    public List<MovimientoInventario> getMovimientosRecientes(int n) {
        List<MovimientoInventario> recientes = new ArrayList<>();
        for (MovimientoInventario m : historial.reversed()) {
            if (recientes.size() >= n) {
                break;
            }
            recientes.add(m);
        }
        return recientes;
    }

    // ###### PRIVADOS ######
    // ###### BUSCA PRODUCTOS DADOS DE BAJA ######
    private Producto obtener(String codigo) throws BodegaException {
        return repositorio.buscar(codigo).orElseThrow(() -> BodegaException.productoNoEncontrado(codigo));
    }

    private void registrar(Producto p, TipoMovimiento tipo, double cantidad, String motivo) {
        historial.add(new MovimientoInventario(p, tipo, cantidad, motivo, p.getStock()));
    }
}
