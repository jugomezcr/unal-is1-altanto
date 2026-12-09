package co.edu.unal.sweng1.altanto.negocio.excepcion;

import java.time.YearMonth;

/**
 * Se lanza al confirmar el cierre de un mes que ya está cerrado (CU-06-HU-02):
 * un mes se cierra una sola vez.
 */
public class CierreDuplicadoException extends ReglaDeNegocioException {

    public CierreDuplicadoException(YearMonth mes) {
        super("El mes " + mes.getYear() + "-" + String.format("%02d", mes.getMonthValue())
                + " ya está cerrado. Un mes se cierra una sola vez.");
    }
}
