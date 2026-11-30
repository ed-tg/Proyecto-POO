package bodeganila.pago;

import bodeganila.excepciones.BodegaException;

import java.math.BigDecimal;

public sealed interface MetodoPago permits Efectivo, BilleteraDigital {

    // ###### NOMBRE MOSTRADO EN EL TICKER Y REPORTES ######
    String getNombre();

    /*
    ######
    PROCESA EL PAGO.
    REPORTA EL VUELTO A ENTREGAR.
    MANEJOR DE ERRORES
    ######
    */
    BigDecimal procesarPago(BigDecimal total) throws BodegaException;
}
