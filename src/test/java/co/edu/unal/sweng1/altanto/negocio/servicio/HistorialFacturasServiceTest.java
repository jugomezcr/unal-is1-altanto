package co.edu.unal.sweng1.altanto.negocio.servicio;

import static org.assertj.core.api.Assertions.assertThat;

import co.edu.unal.sweng1.altanto.negocio.dto.FacturaConPagos;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Prueba de INTEGRACIÓN del historial (CU-05-HU-02): servicio real con H2 cargada con
 * schema.sql y data.sql. {@code @Transactional} deshace lo guardado al terminar cada prueba.
 */
@SpringBootTest
@Transactional
class HistorialFacturasServiceTest {

    private static final Long HARINERA = 1L;
    private static final Long LEVAPAN = 2L;
    private static final Long POSTOBON = 4L;

    @Autowired
    private HistorialFacturasService service;
    @Autowired
    private FacturaService facturaService;
    @Autowired
    private PagoService pagoService;

    @Test
    void consultaSoloLasFacturasDelProveedorConSusPagos() {
        LocalDate hoy = LocalDate.now();
        Factura vieja = facturaService.registrar(
                HARINERA, "HIST-1", hoy.minusDays(2), new BigDecimal("100000.00"));
        Factura nueva = facturaService.registrar(
                HARINERA, "HIST-2", hoy.minusDays(1), new BigDecimal("50000.00"));
        facturaService.registrar(LEVAPAN, "HIST-3", hoy, new BigDecimal("70000.00"));

        pagoService.registrar(vieja.getId(), hoy.minusDays(1), new BigDecimal("40000.00"));
        pagoService.registrar(vieja.getId(), hoy, new BigDecimal("10000.00"));
        pagoService.registrar(nueva.getId(), hoy, new BigDecimal("50000.00"));

        List<FacturaConPagos> historial = service.consultar(HARINERA);

        assertThat(historial)
                .extracting(factura -> factura.factura().getNumero())
                .containsExactly("HIST-2", "HIST-1");

        FacturaConPagos laNueva = historial.get(0);
        assertThat(laNueva.pagos()).hasSize(1);
        assertThat(laNueva.totalPagado()).isEqualByComparingTo("50000.00");
        assertThat(laNueva.saldoPendiente()).isEqualByComparingTo("0.00");

        FacturaConPagos laVieja = historial.get(1);
        assertThat(laVieja.pagos())
                .extracting(pago -> pago.getValor().toPlainString())
                .containsExactly("40000.00", "10000.00");
        assertThat(laVieja.totalPagado()).isEqualByComparingTo("50000.00");
        assertThat(laVieja.saldoPendiente()).isEqualByComparingTo("50000.00");
    }

    @Test
    void unProveedorSinFacturasDevuelveUnaListaVacia() {
        assertThat(service.consultar(POSTOBON)).isEmpty();
    }
}
