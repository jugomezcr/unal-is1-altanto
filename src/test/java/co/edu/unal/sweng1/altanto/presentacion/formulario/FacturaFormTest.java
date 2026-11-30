package co.edu.unal.sweng1.altanto.presentacion.formulario;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Prueba UNITARIA del formulario de factura: sin Spring ni base de datos. */
class FacturaFormTest {

    @Test
    void elPagoInicialExigeFechaYValorOAmbosVacios() {
        LocalDate fecha = LocalDate.of(2026, 11, 30);

        assertThat(formulario(null, null).isPagoInicialCompleto()).isTrue();
        assertThat(formulario(fecha, BigDecimal.TEN).isPagoInicialCompleto()).isTrue();
        assertThat(formulario(fecha, null).isPagoInicialCompleto()).isFalse();
        assertThat(formulario(null, BigDecimal.TEN).isPagoInicialCompleto()).isFalse();
    }

    private static FacturaForm formulario(LocalDate fechaPago, BigDecimal valorPago) {
        FacturaForm form = new FacturaForm();
        form.setFechaPago(fechaPago);
        form.setValorPago(valorPago);
        return form;
    }
}
