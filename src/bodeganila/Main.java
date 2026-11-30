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

public class Main {

    public static void main(String[] args) throws BodegaException {
        Inventario inventario = new Inventario();
        DatosQuiosco.cargarCatalogo(inventario);

        VentaService ventaService = new VentaService(inventario);
        ReporteService reporteService = new ReporteService(ventaService, inventario);

        boolean consola = java.util.Arrays.stream(args).anyMatch("consola"::equalsIgnoreCase);
        boolean interfazGrafica = !consola && !GraphicsEnvironment.isHeadless();
        boolean sinDemo = java.util.Arrays.stream(args).anyMatch("sin-demo"::equalsIgnoreCase);
        // En la ventana se cargan ejemplos por defecto; sin-demo permite iniciar sin ellos.
        boolean demo = !sinDemo && (interfazGrafica
                || java.util.Arrays.stream(args).anyMatch("demo"::equalsIgnoreCase));
        if (demo) {
            DatosQuiosco.cargarVentasDeEjemplo(ventaService);
        }

        if (!interfazGrafica) {
            new Menu(inventario, ventaService, reporteService).iniciar();
        } else {
            SwingUtilities.invokeLater(() -> {
                Pantalla pantalla = new Pantalla(inventario, ventaService, reporteService);
                if (demo) pantalla.setTitle(pantalla.getTitle() + " - Ventas de ejemplo");
                pantalla.setVisible(true);
            });
        }
    }
}
