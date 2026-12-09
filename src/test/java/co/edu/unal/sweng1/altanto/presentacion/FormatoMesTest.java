package co.edu.unal.sweng1.altanto.presentacion;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.YearMonth;
import org.junit.jupiter.api.Test;

class FormatoMesTest {

    @Test
    void formateaMesesEnEspanol() {
        assertThat(FormatoMes.formatear(YearMonth.of(2026, 1))).isEqualTo("2026-enero");
        assertThat(FormatoMes.formatear(YearMonth.of(2026, 11))).isEqualTo("2026-noviembre");
        assertThat(FormatoMes.formatear(YearMonth.of(2026, 12))).isEqualTo("2026-diciembre");
    }

    @Test
    void formateaAnioYMesParaElHistorial() {
        assertThat(FormatoMes.formatear(2026, 11)).isEqualTo("2026-noviembre");
    }

    @Test
    void ofreceLosDoceMesesEnOrden() {
        assertThat(FormatoMes.meses())
                .hasSize(12)
                .containsExactly(
                        new FormatoMes.OpcionMes(1, "enero"),
                        new FormatoMes.OpcionMes(2, "febrero"),
                        new FormatoMes.OpcionMes(3, "marzo"),
                        new FormatoMes.OpcionMes(4, "abril"),
                        new FormatoMes.OpcionMes(5, "mayo"),
                        new FormatoMes.OpcionMes(6, "junio"),
                        new FormatoMes.OpcionMes(7, "julio"),
                        new FormatoMes.OpcionMes(8, "agosto"),
                        new FormatoMes.OpcionMes(9, "septiembre"),
                        new FormatoMes.OpcionMes(10, "octubre"),
                        new FormatoMes.OpcionMes(11, "noviembre"),
                        new FormatoMes.OpcionMes(12, "diciembre"));
    }
}
