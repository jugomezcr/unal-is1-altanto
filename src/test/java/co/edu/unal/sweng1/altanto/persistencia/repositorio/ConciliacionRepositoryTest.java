package co.edu.unal.sweng1.altanto.persistencia.repositorio;

import static org.assertj.core.api.Assertions.assertThat;

import co.edu.unal.sweng1.altanto.persistencia.entidad.ConciliacionDiaria;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

/**
 * Pruebas de agregación en {@link ConciliacionRepository} para el cierre mensual (CU-06-HU-01):
 * suma de ventas y listado de fechas conciliadas confirmadas por rango inclusivo.
 */
@DataJpaTest
class ConciliacionRepositoryTest {

    @Autowired
    private ConciliacionRepository conciliacionRepository;

    private void guardar(LocalDate fecha, String venta, boolean confirmada) {
        ConciliacionDiaria conciliacion = new ConciliacionDiaria();
        conciliacion.setFechaConciliacion(fecha);
        conciliacion.setTotalVentaReporteZ(new BigDecimal(venta));
        if (confirmada) {
            conciliacion.confirmar();
        }
        conciliacionRepository.save(conciliacion);
    }

    @Test
    void sumaVentasSoloDeConciliacionesConfirmadasEnElRangoInclusivo() {
        guardar(LocalDate.of(2025, 3, 31), "500000.00", true);
        guardar(LocalDate.of(2025, 4, 1), "120000.50", true);
        guardar(LocalDate.of(2025, 4, 15), "80000.25", true);
        guardar(LocalDate.of(2025, 4, 20), "999999.00", false);
        guardar(LocalDate.of(2025, 4, 30), "50000.25", true);
        guardar(LocalDate.of(2025, 5, 1), "700000.00", true);

        BigDecimal total = conciliacionRepository.sumarVentasEntre(
                LocalDate.of(2025, 4, 1), LocalDate.of(2025, 4, 30));

        assertThat(total).isEqualByComparingTo("250001.00");
        assertThat(conciliacionRepository.sumarVentasEntre(
                LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31)))
                .isEqualByComparingTo("0");
    }

    @Test
    void listaSoloFechasDeConciliacionesConfirmadasEnElRango() {
        guardar(LocalDate.of(2025, 3, 31), "10000.00", true);
        guardar(LocalDate.of(2025, 4, 1), "10000.00", true);
        guardar(LocalDate.of(2025, 4, 2), "20000.00", false);
        guardar(LocalDate.of(2025, 4, 30), "30000.00", true);
        guardar(LocalDate.of(2025, 5, 1), "40000.00", true);

        List<LocalDate> fechas = conciliacionRepository.listarFechasEntre(
                LocalDate.of(2025, 4, 1), LocalDate.of(2025, 4, 30));

        assertThat(fechas).containsExactlyInAnyOrder(
                LocalDate.of(2025, 4, 1), LocalDate.of(2025, 4, 30));
    }
}
