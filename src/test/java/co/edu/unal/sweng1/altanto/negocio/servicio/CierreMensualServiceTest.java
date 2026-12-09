package co.edu.unal.sweng1.altanto.negocio.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.edu.unal.sweng1.altanto.negocio.dto.ResumenCierre;
import co.edu.unal.sweng1.altanto.negocio.excepcion.CierreDuplicadoException;
import co.edu.unal.sweng1.altanto.persistencia.entidad.CierreMensual;
import co.edu.unal.sweng1.altanto.persistencia.entidad.ConciliacionDiaria;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Pago;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Proveedor;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.CierreMensualRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.ConciliacionRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.FacturaRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.PagoRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.ProveedorRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Prueba de INTEGRACIÓN del cierre del mes (CU-06): servicio real con H2 cargada con
 * schema.sql y data.sql. Usa meses sin datos de ejemplo.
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
    @Autowired
    private CierreMensualRepository cierreMensualRepository;
    @Autowired
    private ProveedorRepository proveedorRepository;
    @Autowired
    private FacturaRepository facturaRepository;
    @Autowired
    private PagoRepository pagoRepository;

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

    @Test
    void calculaVentasMenosPagosConResultadoNegativoYSinGuardarHastaConfirmar() {
        YearMonth abril2025 = YearMonth.of(2025, 4);
        conciliar(LocalDate.of(2025, 4, 5), "250000.00", true);
        Proveedor harinera = proveedorRepository.findById(1L).orElseThrow();
        Factura factura = facturaRepository.save(new Factura(
                harinera, "SERV-C6-1", LocalDate.of(2025, 4, 2), new BigDecimal("500000.00")));
        pagoRepository.save(new Pago(factura, LocalDate.of(2025, 4, 10), new BigDecimal("400000.00")));
        long cierresAntes = cierreMensualRepository.count();

        ResumenCierre resumen = service.calcular(abril2025);

        assertThat(resumen.totalVentas()).isEqualByComparingTo("250000.00");
        assertThat(resumen.totalPagos()).isEqualByComparingTo("400000.00");
        assertThat(resumen.resultado()).isEqualByComparingTo("-150000.00");
        assertThat(cierreMensualRepository.count()).isEqualTo(cierresAntes);

        CierreMensual guardado = service.confirmar(abril2025);

        assertThat(cierreMensualRepository.count()).isEqualTo(cierresAntes + 1);
        assertThat(guardado.getTotalVentas()).isEqualByComparingTo("250000.00");
        assertThat(guardado.getTotalPagos()).isEqualByComparingTo("400000.00");
        assertThat(guardado.getResultado()).isEqualByComparingTo("-150000.00");
    }

    @Test
    void calculaYConfirmaMesSinVentasNiPagos() {
        YearMonth febrero2025 = YearMonth.of(2025, 2);

        ResumenCierre resumen = service.calcular(febrero2025);

        assertThat(resumen.totalVentas()).isEqualByComparingTo("0");
        assertThat(resumen.totalPagos()).isEqualByComparingTo("0");
        assertThat(resumen.resultado()).isEqualByComparingTo("0");
        assertThat(resumen.diasSinConciliar()).hasSize(28);

        CierreMensual cierre = service.confirmar(febrero2025);
        assertThat(cierre.getResultado()).isEqualByComparingTo("0");
    }
}
