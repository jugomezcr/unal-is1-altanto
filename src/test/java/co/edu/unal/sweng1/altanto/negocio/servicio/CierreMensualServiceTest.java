package co.edu.unal.sweng1.altanto.negocio.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.edu.unal.sweng1.altanto.negocio.dto.ResumenCierre;
import co.edu.unal.sweng1.altanto.negocio.excepcion.CierreDuplicadoException;
import co.edu.unal.sweng1.altanto.persistencia.entidad.CierreMensual;
import co.edu.unal.sweng1.altanto.persistencia.entidad.ConciliacionDiaria;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.ConciliacionRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Prueba de INTEGRACIÓN del cierre del mes (CU-06): servicio real con H2 cargada con
 * schema.sql y data.sql. Usa marzo de 2027, un mes sin datos de ejemplo.
 * {@code @Transactional} deshace lo guardado al terminar cada prueba.
 */
@SpringBootTest
@Transactional
class CierreMensualServiceTest {

    private static final YearMonth MES = YearMonth.of(2027, 3);

    @Autowired
    private CierreMensualService service;
    @Autowired
    private ConciliacionRepository conciliacionRepository;

    /** Guarda una conciliación; si {@code confirmada}, la confirma (los borradores no suman). */
    private void conciliar(LocalDate fecha, String venta, boolean confirmada) {
        ConciliacionDiaria conciliacion = new ConciliacionDiaria();
        conciliacion.setFechaConciliacion(fecha);
        conciliacion.setTotalVentaReporteZ(new BigDecimal(venta));
        if (confirmada) {
            conciliacion.confirmar();
        }
        conciliacionRepository.save(conciliacion);
    }

    @Test
    void calculaVentasSoloConfirmadasYListaLosDiasSinConciliar() {
        conciliar(LocalDate.of(2027, 3, 1), "100000.00", true);
        conciliar(LocalDate.of(2027, 3, 2), "50000.00", true);
        conciliar(LocalDate.of(2027, 3, 3), "999999.00", false); // borrador: no suma

        ResumenCierre resumen = service.calcular(MES);

        assertThat(resumen.totalVentas()).isEqualByComparingTo("150000.00");
        assertThat(resumen.totalPagos()).isEqualByComparingTo("0");
        assertThat(resumen.resultado()).isEqualByComparingTo("150000.00");
        assertThat(resumen.diasSinConciliar()).hasSize(29); // 31 días - 2 confirmados
        assertThat(resumen.tieneDiasSinConciliar()).isTrue();
    }

    @Test
    void unMesSeCierraUnaSolaVez() {
        conciliar(LocalDate.of(2027, 3, 1), "100000.00", true);

        CierreMensual cierre = service.confirmar(MES);

        assertThat(cierre.getResultado()).isEqualByComparingTo("100000.00");
        assertThat(service.historial()).extracting(CierreMensual::getMes).contains(3);
        assertThatThrownBy(() -> service.confirmar(MES))
                .isInstanceOf(CierreDuplicadoException.class);
    }
}
