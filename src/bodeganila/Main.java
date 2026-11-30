package bodeganila;

import bodeganila.datos.DatosQuiosco;
import bodeganila.excepciones.BodegaException;
import bodeganila.servicio.Inventario;
import bodeganila.servicio.ReporteService;
import bodeganila.servicio.VentaService;
import bodeganila.ui.Menu;
import bodeganila.ui.Pantalla;
import java.awt.GraphicsEnvironment;
import javax.swing.SwingUtilities;

/**
 * Punto de entrada: arma los objetos y los conecta entre sí.
 * Con el argumento "demo" también carga ventas de ejemplo para ver los reportes con datos.
 */
public class Main {

    public static void main(String[] args) throws BodegaException {
        Inventario inventario = new Inventario();
        DatosQuiosco.cargarCatalogo(inventario);

        VentaService ventaService = new VentaService(inventario);
        ReporteService reporteService = new ReporteService(ventaService, inventario);

        boolean demo = java.util.Arrays.stream(args).anyMatch("demo"::equalsIgnoreCase);
        boolean consola = java.util.Arrays.stream(args).anyMatch("consola"::equalsIgnoreCase);
        if (demo) {
            DatosQuiosco.cargarVentasDeEjemplo(ventaService);
        }

        if (consola || GraphicsEnvironment.isHeadless()) {
            new Menu(inventario, ventaService, reporteService).iniciar();
        } else {
            SwingUtilities.invokeLater(() -> new Pantalla(inventario, ventaService, reporteService).setVisible(true));
        }
    }
}
