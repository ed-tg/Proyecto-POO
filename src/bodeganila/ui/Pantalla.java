package bodeganila.ui;

import bodeganila.modelo.*;
import bodeganila.pago.*;
import bodeganila.servicio.*;
import bodeganila.util.Dinero;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Ventana de ventas, productos, inventario y reportes.
 */
public class Pantalla extends JFrame {

    private final Inventario inventario;
    private final VentaService ventas;
    private final ReporteService reportes;
    private final JTextField codigo = new JTextField(10), cantidad = new JTextField("1", 6);
    private final JLabel producto = new JLabel("—"), precio = new JLabel("—"), stock = new JLabel("—");
    private final JLabel total = new JLabel("S/ 0.00");
    private final DefaultTableModel detalle = tabla("Código", "Producto", "Cantidad", "Precio", "Subtotal");
    private final DefaultTableModel catalogo = tabla("Código", "Producto", "Categoría", "Precio", "Stock", "Unidad", "Mínimo");
    private final JTable tablaDetalle = new JTable(detalle), tablaCatalogo = new JTable(catalogo);
    private final JTextField filtro = new JTextField(18);
    private final JTextArea reporte = new JTextArea();
    private final JTabbedPane pestanas = new JTabbedPane();

    public Pantalla(Inventario inventario, VentaService ventas, ReporteService reportes) {
        super("Bodega Nila - Sistema de ventas");
        this.inventario = inventario;
        this.ventas = ventas;
        this.reportes = reportes;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(850, 600));
        pestanas.addTab("Ventas", panelVentas());
        pestanas.addTab("Productos e inventario", panelProductos());
        pestanas.addTab("Reportes", panelReportes());
        add(pestanas);
        ventas.iniciarVenta();
        actualizarTodo();
        pack();
        setLocationRelativeTo(null);
    }

    /**
     * Construye el formulario y la tabla de la venta en curso.
     */
    private JPanel panelVentas() {
        JPanel panel = base();
        JPanel datos = new JPanel(new GridLayout(3, 4, 10, 8));
        datos.setBorder(BorderFactory.createTitledBorder("Buscar y agregar producto"));
        datos.add(new JLabel("Código del producto"));
        datos.add(codigo);
        datos.add(boton("Buscar", this::buscarProducto));
        datos.add(new JLabel());
        datos.add(new JLabel("Producto"));
        datos.add(producto);
        datos.add(new JLabel("Precio"));
        datos.add(precio);
        datos.add(new JLabel("Stock disponible"));
        datos.add(stock);
        JPanel ingreso = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        ingreso.add(new JLabel("Cantidad"));
        ingreso.add(cantidad);
        ingreso.add(boton("Agregar", this::agregar));
        datos.add(ingreso);
        panel.add(datos, BorderLayout.NORTH);
        panel.add(new JScrollPane(tablaDetalle), BorderLayout.CENTER);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        acciones.add(boton("Quitar seleccionado", this::quitar));
        acciones.add(boton("Cancelar venta", this::cancelar));
        acciones.add(new JLabel("Total a pagar:"));
        total.setFont(total.getFont().deriveFont(Font.BOLD, 20f));
        acciones.add(total);
        acciones.add(boton("Cobrar", this::cobrar));
        panel.add(acciones, BorderLayout.SOUTH);
        codigo.addActionListener(e -> ejecutar(this::buscarProducto));
        codigo.getDocument().addDocumentListener(new DocumentListener() {
            private void limpiar() {
                producto.setText("—");
                precio.setText("—");
                stock.setText("—");
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                limpiar();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                limpiar();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                limpiar();
            }
        });
        return panel;
    }

    /**
     * Presenta el catálogo y sus operaciones de mantenimiento.
     */
    private JPanel panelProductos() {
        JPanel panel = base();
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT));
        barra.add(new JLabel("Buscar por nombre:"));
        barra.add(filtro);
        barra.add(boton("Buscar", this::actualizarCatalogo));
        barra.add(boton("Mostrar todos", () -> {
            filtro.setText("");
            actualizarCatalogo();
        }));
        barra.add(boton("Registrar", this::registrar));
        panel.add(barra, BorderLayout.NORTH);
        tablaCatalogo.setAutoCreateRowSorter(true);
        panel.add(new JScrollPane(tablaCatalogo), BorderLayout.CENTER);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT));
        acciones.add(boton("Usar en venta", () -> {
            codigo.setText(codigoSeleccionado());
            buscarProducto();
            pestanas.setSelectedIndex(0);
        }));
        acciones.add(boton("Cambiar precio", this::cambiarPrecio));
        acciones.add(boton("Reponer", () -> movimiento(false)));
        acciones.add(boton("Registrar merma", () -> movimiento(true)));
        acciones.add(boton("Historial", this::historial));
        acciones.add(boton("Dar de baja", this::baja));
        panel.add(acciones, BorderLayout.SOUTH);
        filtro.addActionListener(e -> actualizarCatalogo());
        return panel;
    }

    /**
     * Presenta reportes calculados con los datos de la sesión.
     */
    private JPanel panelReportes() {
        JPanel panel = base();
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT));
        botones.add(boton("Ventas de hoy", () -> reporte.setText(reportes.generarReporteVentasDia(LocalDate.now()))));
        botones.add(boton("Stock bajo", () -> reporte.setText(reportes.generarReporteStockBajo())));
        botones.add(boton("Más vendidos", this::masVendidos));
        botones.add(boton("Ganancia de hoy", () -> reporte.setText("Ganancia estimada: " + Dinero.formatear(reportes.gananciaEstimada(LocalDate.now())))));
        botones.add(boton("Valor del inventario", () -> reporte.setText("A costo: " + Dinero.formatear(inventario.calcularValorInventario()) + "\nA precio de venta: " + Dinero.formatear(inventario.calcularValorDeVenta()))));
        botones.add(boton("Ventas recientes", this::ventasRecientes));
        botones.add(boton("Ver ticket", this::verTicket));
        botones.add(boton("Anular venta", this::anularVenta));
        panel.add(botones, BorderLayout.NORTH);
        reporte.setEditable(false);
        reporte.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        panel.add(new JScrollPane(reporte), BorderLayout.CENTER);
        return panel;
    }

    private void buscarProducto() throws Exception {
        Producto p = inventario.buscarPorCodigo(codigo.getText());
        codigo.setText(p.getCodigo());
        producto.setText(p.getNombre());
        precio.setText(Dinero.formatear(p.getPrecio()) + " / " + p.getUnidadMedida().getAbreviatura());
        stock.setText(p.formatearCantidad(p.getStock()) + " " + p.getUnidadMedida().getAbreviatura());
    }

    private void agregar() throws Exception {
        ventas.agregarProducto(codigo.getText(), numero(cantidad.getText()));
        buscarProducto();
        actualizarDetalle();
    }

    private void quitar() {
        int fila = tablaDetalle.getSelectedRow();
        if (fila < 0) {
            throw new IllegalArgumentException("Selecciona un producto de la venta.");
        }
        ventas.quitarProducto(detalle.getValueAt(tablaDetalle.convertRowIndexToModel(fila), 0).toString());
        actualizarDetalle();
    }

    private void cancelar() {
        if (!ventas.getVentaActual().estaVacia() && JOptionPane.showConfirmDialog(this, "¿Cancelar la venta actual?", "Confirmar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        ventas.cancelarVenta();
        ventas.iniciarVenta();
        actualizarTodo();
    }

    /**
     * Solicita el pago y muestra el ticket al completar la venta.
     */
    private void cobrar() throws Exception {
        if (ventas.getVentaActual().estaVacia()) {
            throw new IllegalArgumentException("Agrega al menos un producto.");
        }
        String[] opciones = {"Efectivo", "Yape", "Plin"};
        String elegido = (String) JOptionPane.showInputDialog(this, "Selecciona el método de pago", "Cobrar " + Dinero.formatear(ventas.getVentaActual().getTotal()), JOptionPane.QUESTION_MESSAGE, null, opciones, opciones[0]);
        if (elegido == null) {
            return;
        }
        MetodoPago pago;
        if (elegido.equals("Efectivo")) {
            String monto = JOptionPane.showInputDialog(this, "Monto recibido:");
            if (monto == null) {
                return;
            }
            pago = new Efectivo(dinero(monto));
        } else {
            String operacion = JOptionPane.showInputDialog(this, "Número de operación (opcional):");
            if (operacion == null) {
                return;
            }
            pago = new BilleteraDigital(elegido.equals("Yape") ? BilleteraDigital.Proveedor.YAPE : BilleteraDigital.Proveedor.PLIN, operacion);
        }
        Venta venta = ventas.finalizarVenta(pago);
        ventas.iniciarVenta();
        actualizarTodo();
        mostrarTexto("Ticket", venta.generarTicket());
    }

    /**
     * Solicita los datos de un producto nuevo.
     */
    private void registrar() throws Exception {
        JTextField cod = new JTextField(), nombre = new JTextField(), pv = new JTextField(), costo = new JTextField("0"), inicial = new JTextField("0"), minimo = new JTextField("0"), piezas = new JTextField("1");
        JComboBox<String> tipo = new JComboBox<>(new String[]{"Por unidad", "Por paquete", "Por peso (kg)"});
        JComboBox<Categoria> categoria = new JComboBox<>(Categoria.values());
        JPanel formulario = new JPanel(new GridLayout(0, 2, 8, 5));
        Object[][] campos = {{"Tipo", tipo}, {"Código", cod}, {"Nombre", nombre}, {"Categoría", categoria}, {"Precio de venta", pv}, {"Costo (0 si se desconoce)", costo}, {"Stock inicial", inicial}, {"Stock mínimo", minimo}, {"Piezas por paquete", piezas}};
        for (Object[] campo : campos) {
            formulario.add(new JLabel((String) campo[0]));
            formulario.add((Component) campo[1]);
        }
        if (JOptionPane.showConfirmDialog(this, formulario, "Registrar producto", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        BigDecimal precioVenta = dinero(pv.getText()), precioCosto = dinero(costo.getText());
        if (precioCosto.signum() < 0) {
            throw new IllegalArgumentException("El costo no puede ser negativo.");
        }
        double s = numero(inicial.getText()), m = numero(minimo.getText());
        Categoria c = (Categoria) categoria.getSelectedItem();
        Producto p = switch (tipo.getSelectedIndex()) {
            case 0 ->
                new ProductoPorUnidad(cod.getText(), nombre.getText(), c, precioVenta, s, m);
            case 1 ->
                new ProductoPorPaquete(cod.getText(), nombre.getText(), c, precioVenta, s, m, Integer.parseInt(piezas.getText().trim()));
            default ->
                new ProductoPorPeso(cod.getText(), nombre.getText(), c, precioVenta, s, m);
        };
        if (precioCosto.signum() > 0) {
            p.setPrecioCosto(precioCosto);
        }
        inventario.agregarProducto(p);
        actualizarCatalogo();
    }

    private void cambiarPrecio() throws Exception {
        Producto p = inventario.buscarPorCodigo(codigoSeleccionado());
        String valor = JOptionPane.showInputDialog(this, "Nuevo precio:", p.getPrecio());
        if (valor != null) {
            p.setPrecio(dinero(valor));
            actualizarTodo();
        }
    }

    private void movimiento(boolean merma) throws Exception {
        String cod = codigoSeleccionado();
        String valor = JOptionPane.showInputDialog(this, merma ? "Cantidad perdida:" : "Cantidad a reponer:");
        if (valor == null) {
            return;
        }
        if (merma) {
            String motivo = JOptionPane.showInputDialog(this, "Motivo de la merma:");
            if (motivo == null) {
                return;
            }
            if (motivo.isBlank()) {
                throw new IllegalArgumentException("Indica el motivo.");
            }
            inventario.registrarAjuste(cod, numero(valor), motivo.trim());
        } else {
            inventario.reponer(cod, numero(valor), "Reposición");
        }
        actualizarTodo();
    }

    private void historial() {
        StringBuilder texto = new StringBuilder();
        for (MovimientoInventario m : inventario.getHistorialDe(codigoSeleccionado())) {
            texto.append(m).append('\n');
        }
        mostrarTexto("Historial de inventario", texto.isEmpty() ? "Sin movimientos." : texto.toString());
    }

    private void baja() throws Exception {
        String cod = codigoSeleccionado();
        if (JOptionPane.showConfirmDialog(this, "¿Dar de baja el producto " + cod + "?", "Confirmar", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            inventario.darDeBaja(cod);
            actualizarTodo();
        }
    }

    private void masVendidos() {
        StringBuilder texto = new StringBuilder("PRODUCTOS MÁS VENDIDOS\n\n");
        for (var entrada : reportes.productosMasVendidos(5)) {
            texto.append(entrada.getKey()).append(": ").append(entrada.getValue()).append('\n');
        }
        reporte.setText(texto.toString());
    }

    private void ventasRecientes() {
        StringBuilder texto = new StringBuilder("VENTAS RECIENTES\n\n");
        for (Venta v : ventas.getVentasRecientes()) {
            texto.append("N° ").append(v.getNumero()).append(" | ").append(v.getEstado()).append(" | ").append(Dinero.formatear(v.getTotal())).append('\n');
        }
        reporte.setText(texto.toString());
    }

    private void verTicket() {
        String numero = JOptionPane.showInputDialog(this, "Número de venta:");
        if (numero != null) {
            mostrarTexto("Ticket", ventas.buscarVenta(Integer.parseInt(numero.trim())).generarTicket());
        }
    }

    private void anularVenta() throws Exception {
        String numero = JOptionPane.showInputDialog(this, "Número de venta a anular:");
        if (numero == null) {
            return;
        }
        int n = Integer.parseInt(numero.trim());
        if (JOptionPane.showConfirmDialog(this, "¿Anular la venta N° " + n + " y devolver el stock?", "Confirmar", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            ventas.anularVenta(n);
            actualizarTodo();
            ventasRecientes();
        }
    }

    private String codigoSeleccionado() {
        int fila = tablaCatalogo.getSelectedRow();
        if (fila < 0) {
            throw new IllegalArgumentException("Selecciona un producto del catálogo.");
        }
        return catalogo.getValueAt(tablaCatalogo.convertRowIndexToModel(fila), 0).toString();
    }

    private void actualizarTodo() {
        actualizarDetalle();
        actualizarCatalogo();
        producto.setText("—");
        precio.setText("—");
        stock.setText("—");
    }

    private void actualizarDetalle() {
        detalle.setRowCount(0);
        for (DetalleVenta d : ventas.getVentaActual()) {
            detalle.addRow(new Object[]{d.getProducto().getCodigo(), d.getNombreAplicado(), d.getCantidadTexto(), Dinero.formatear(d.getPrecioAplicado()), Dinero.formatear(d.getSubtotal())});
        }
        total.setText(Dinero.formatear(ventas.getVentaActual().getTotal()));
    }

    private void actualizarCatalogo() {
        catalogo.setRowCount(0);
        for (Producto p : inventario.buscarPorNombre(filtro.getText())) {
            catalogo.addRow(new Object[]{p.getCodigo(), p.getNombre(), p.getCategoria(),
                Dinero.formatear(p.getPrecio()), p.formatearCantidad(p.getStock()),
                p.getUnidadMedida().getAbreviatura(), p.formatearCantidad(p.getStockMinimo())});
        }
    }

    private static double numero(String texto) {
        return Double.parseDouble(texto.trim().replace(',', '.'));
    }

    private static BigDecimal dinero(String texto) {
        return new BigDecimal(texto.trim().replace(',', '.'));
    }

    private JPanel base() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        return p;
    }

    private static DefaultTableModel tabla(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
    }

    private JButton boton(String texto, Accion accion) {
        JButton b = new JButton(texto);
        b.addActionListener(e -> ejecutar(accion));
        return b;
    }

    private void ejecutar(Accion accion) {
        try {
            accion.ejecutar();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage() == null ? "Revisa los datos ingresados." : e.getMessage(), "Aviso", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void mostrarTexto(String titulo, String texto) {
        JTextArea area = new JTextArea(texto, 18, 55);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), titulo, JOptionPane.INFORMATION_MESSAGE);
    }

    @FunctionalInterface
    private interface Accion {

        void ejecutar() throws Exception;
    }
}
