package co.edu.unal.sweng1.altanto.negocio.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.edu.unal.sweng1.altanto.negocio.excepcion.ReglaDeNegocioException;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Pago;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.FacturaRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.PagoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Comprueba lo que queda de verdad en la base (CU-05-HU-02). NO lleva {@code @Transactional}:
 * ver {@link FacturaPersistenciaTest}. Al terminar cada prueba se borra lo que creó,
 * primero los pagos y después las facturas.
 */
@SpringBootTest
class PagoPersistenciaTest {

    private static final Long HARINERA = 1L;
    private static final LocalDate AYER = LocalDate.now().minusDays(1);

    @Autowired
    private PagoService service;
    @Autowired
    private FacturaService facturaService;
    @Autowired
    private PagoRepository pagoRepository;
    @Autowired
    private FacturaRepository facturaRepository;
    @Autowired
    private TransactionTemplate transactionTemplate;

    private final List<Long> pagosCreados = new CopyOnWriteArrayList<>();
    private final List<Long> facturasCreadas = new CopyOnWriteArrayList<>();

    @AfterEach
    void borrarLoCreado() {
        pagosCreados.forEach(pagoRepository::deleteById);
        facturasCreadas.forEach(facturaRepository::deleteById);
    }

    /** Precisión y escala no se validan al arrancar: hay que probarlas guardando. */
    @Test
    void guardaYLeeLosValoresLimite() {
        Factura grande = crearFactura("PAGO-PERS-1", new BigDecimal("9999999999.99"));
        Factura pequena = crearFactura("PAGO-PERS-2", new BigDecimal("0.01"));

        Pago maximo = registrar(grande.getId(), new BigDecimal("9999999999.99"));
        Pago minimo = registrar(pequena.getId(), new BigDecimal("0.01"));

        Pago leido = pagoRepository.findById(maximo.getId()).orElseThrow();
        assertThat(leido).isNotSameAs(maximo);
        assertThat(leido.getFactura().getId()).isEqualTo(grande.getId());
        assertThat(leido.getFecha()).isEqualTo(AYER);
        assertThat(leido.getValor()).isEqualByComparingTo("9999999999.99");
        assertThat(pagoRepository.findById(minimo.getId()).orElseThrow().getValor())
                .isEqualByComparingTo("0.01");
    }

    /**
     * Dos pagos a la vez que juntos superan el saldo. El primero deja su transacción abierta
     * un momento; el segundo debe esperar el bloqueo de la factura y luego ser rechazado.
     */
    @Test
    void dosPagosSimultaneosNoSuperanElSaldo() throws Exception {
        Long facturaId = crearFactura("PAGO-PERS-3", new BigDecimal("100000")).getId();
        CountDownLatch elPrimeroRegistro = new CountDownLatch(1);
        CountDownLatch elSegundoTermino = new CountDownLatch(1);

        try (ExecutorService hilos = Executors.newFixedThreadPool(2)) {
            Future<?> primero = hilos.submit(() -> transactionTemplate.executeWithoutResult(tx -> {
                registrar(facturaId, new BigDecimal("60000"));
                elPrimeroRegistro.countDown();
                esperar(elSegundoTermino, 500);
            }));
            Future<?> segundo = hilos.submit(() -> {
                esperar(elPrimeroRegistro, 5_000);
                try {
                    registrar(facturaId, new BigDecimal("60000"));
                } finally {
                    elSegundoTermino.countDown();
                }
            });

            primero.get(10, TimeUnit.SECONDS);
            assertThatThrownBy(() -> segundo.get(10, TimeUnit.SECONDS))
                    .hasCauseInstanceOf(ReglaDeNegocioException.class);
        }

        assertThat(service.pagosDeFactura(facturaId)).hasSize(1);
        assertThat(service.saldoPendiente(facturaId)).isEqualByComparingTo("40000");
    }

    private Factura crearFactura(String numero, BigDecimal valor) {
        Factura factura = facturaService.registrar(HARINERA, numero, AYER, valor);
        facturasCreadas.add(factura.getId());
        return factura;
    }

    private Pago registrar(Long facturaId, BigDecimal valor) {
        Pago pago = service.registrar(facturaId, AYER, valor);
        pagosCreados.add(pago.getId());
        return pago;
    }

    /** Espera la señal como máximo ese tiempo y sigue. */
    private static void esperar(CountDownLatch senal, long milisegundos) {
        try {
            senal.await(milisegundos, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
