package bodeganila.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/*
######
USO DE BIGDECIMAL PARA EVITAR ERRORES DE RECONDEO
######
*/
public final class Dinero {

    private Dinero() {}

    // ###### REDONDEAR MONTO ######
    public static BigDecimal redondear(BigDecimal monto) {
        return monto.setScale(2, RoundingMode.HALF_UP);
    }

    public static String formatear(BigDecimal monto) {
        return "S/ " + redondear(monto).toPlainString();
    }
}
