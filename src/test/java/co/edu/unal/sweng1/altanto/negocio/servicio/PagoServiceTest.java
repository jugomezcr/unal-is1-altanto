package co.edu.unal.sweng1.altanto.negocio.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.edu.unal.sweng1.altanto.negocio.excepcion.FacturaNoEncontradaException;
import co.edu.unal.sweng1.altanto.negocio.excepcion.ReglaDeNegocioException;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Pago;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.PagoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Prueba de INTEGRACIÓN de CU-05-HU-02: servicio real con H2 cargada con schema.sql y
 * data.sql. {@code @Transactional} deshace lo guardado al terminar cada prueba.
 */
@SpringBootTest
@Transactional
class PagoServiceTest {

    private static final Long HARINERA = 1L;
    private static final LocalDate HOY = LocalDate.now();
    private static final LocalDate AYER = HOY.minusDays(1);

    @Autowired
    private PagoService service;
    @Autowired
    private FacturaService facturaService;
    @Autowired
    private PagoRepository pagoRepository;

    @Test
    void registrarPagoLoLigaASuFactura() {
        Factura factura = facturaDe100000("PAGO-1");

        Pago pago = service.registrar(factura.getId(), HOY, new BigDecimal("40000.50"));

        Pago guardado = pagoRepository.findById(pago.getId()).orElseThrow();
        assertThat(guardado.getFactura().getId()).isEqualTo(factura.getId());
        assertThat(guardado.getFecha()).isEqualTo(HOY);
        assertThat(guardado.getValor()).isEqualByComparingTo("40000.50");
        assertThat(service.saldoPendiente(factura.getId())).isEqualTo(new BigDecimal("59999.50"));
    }

    @Test
    void dosAbonosPuedenCompletarElValorYDespuesNoSeAdmiteOtro() {
        Factura factura = facturaDe100000("PAGO-2");

        service.registrar(factura.getId(), AYER, new BigDecimal("40000"));
        service.registrar(factura.getId(), HOY, new BigDecimal("60000"));

        assertThat(service.pagosDeFactura(factura.getId())).hasSize(2);
        assertThat(service.saldoPendiente(factura.getId())).isEqualTo(new BigDecimal("0.00"));
        comprobarRechazo(factura.getId(), HOY, new BigDecimal("0.01"),
                "El valor del pago supera el saldo pendiente de la factura ($0.00).");
    }

    @Test
    void rechazaElExcesoConSuMensaje() {
        Factura factura = facturaDe100000("PAGO-3");
        service.registrar(factura.getId(), HOY, new BigDecimal("40000"));

        comprobarRechazo(factura.getId(), HOY, new BigDecimal("60000.01"),
                "El valor del pago supera el saldo pendiente de la factura ($60000.00).");
    }

    @Test
    void admiteUnAnticipo() {
        Factura factura = facturaDe100000("PAGO-4");
        LocalDate antesDeLaFactura = factura.getFecha().minusDays(10);

        Pago pago = service.registrar(factura.getId(), antesDeLaFactura, BigDecimal.TEN);

        assertThat(pago.getFecha()).isEqualTo(antesDeLaFactura);
    }

    @Test
    void rechazaFechaFutura() {
        Factura factura = facturaDe100000("PAGO-5");

        comprobarRechazo(factura.getId(), HOY.plusDays(1), BigDecimal.TEN,
                "La fecha del pago no puede ser futura.");
    }

    @Test
    void rechazaValorCeroONegativo() {
        Factura factura = facturaDe100000("PAGO-6");
        String mensaje = "El valor debe ser mayor que cero.";

        comprobarRechazo(factura.getId(), HOY, BigDecimal.ZERO, mensaje);
        comprobarRechazo(factura.getId(), HOY, new BigDecimal("-1"), mensaje);
    }

    @Test
    void rechazaValorFueraDeFormato() {
        Factura factura = facturaDe100000("PAGO-7");
        String mensaje = "Máximo 10 enteros y 2 decimales.";

        comprobarRechazo(factura.getId(), HOY, new BigDecimal("100.005"), mensaje);
        comprobarRechazo(factura.getId(), HOY, new BigDecimal("10000000000"), mensaje);
    }

    @Test
    void rechazaFechaOValorAusentes() {
        Factura factura = facturaDe100000("PAGO-8");

        comprobarRechazo(factura.getId(), null, BigDecimal.TEN, "Digite la fecha del pago.");
        comprobarRechazo(factura.getId(), HOY, null, "Digite el valor del pago.");
    }

    @Test
    void rechazaUnaFacturaInexistente() {
        assertThatThrownBy(() -> service.registrar(999999L, HOY, BigDecimal.TEN))
                .isInstanceOf(FacturaNoEncontradaException.class);
        assertThatThrownBy(() -> service.saldoPendiente(999999L))
                .isInstanceOf(FacturaNoEncontradaException.class);
    }

    @Test
    void pagosDeFacturaTraeSoloLosSuyosOrdenadosPorFecha() {
        Factura factura = facturaDe100000("PAGO-9");
        Factura otra = facturaDe100000("PAGO-10");
        Pago deHoy = service.registrar(factura.getId(), HOY, BigDecimal.TEN);
        Pago deAyer = service.registrar(factura.getId(), AYER, BigDecimal.ONE);
        service.registrar(otra.getId(), HOY, BigDecimal.TEN);

        assertThat(service.pagosDeFactura(factura.getId()))
                .extracting(Pago::getId)
                .containsExactly(deAyer.getId(), deHoy.getId());
    }

    private Factura facturaDe100000(String numero) {
        return facturaService.registrar(HARINERA, numero, AYER, new BigDecimal("100000"));
    }

    /** El pago se rechaza con ese mensaje exacto y no se guarda ningún pago. */
    private void comprobarRechazo(Long facturaId, LocalDate fecha, BigDecimal valor,
                                  String mensaje) {
        long antes = pagoRepository.count();

        assertThatThrownBy(() -> service.registrar(facturaId, fecha, valor))
                .isInstanceOf(ReglaDeNegocioException.class)
                .hasMessage(mensaje);

        assertThat(pagoRepository.count()).isEqualTo(antes);
    }
}
