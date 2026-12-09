package co.edu.unal.sweng1.altanto.negocio.calculo;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Prueba unitaria del cálculo puro: sin Spring ni base de datos. */
class CalculadoraDiasFaltantesTest {

    private final CalculadoraDiasFaltantes calculadora = new CalculadoraDiasFaltantes();

    @Test
    void devuelveLosDiasDelMesSinConciliacion() {
        // Febrero de 2027 tiene 28 días; solo hay conciliación el 1 y el 28.
        List<LocalDate> faltantes = calculadora.calcular(YearMonth.of(2027, 2),
                List.of(LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 28)));

        assertThat(faltantes).hasSize(26)
                .first().isEqualTo(LocalDate.of(2027, 2, 2));
        assertThat(faltantes).last().isEqualTo(LocalDate.of(2027, 2, 27));
    }
}
