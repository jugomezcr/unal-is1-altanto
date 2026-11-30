package co.edu.unal.sweng1.altanto.negocio.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.edu.unal.sweng1.altanto.negocio.excepcion.FacturaDuplicadaException;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Proveedor;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.FacturaRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.ProveedorRepository;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Comprueba lo que queda de verdad en la base (CU-05-HU-01). NO lleva {@code @Transactional}:
 * cada operación confirma su propia transacción, así que la lectura viene de la base y no de
 * lo que Hibernate tiene en memoria. Como nada se deshace solo, al terminar cada prueba se
 * borra lo que creó. La base en memoria se comparte con las demás pruebas.
 */
@SpringBootTest
class FacturaPersistenciaTest {

    private static final Long HARINERA = 1L;
    private static final LocalDate AYER = LocalDate.now().minusDays(1);

    @Autowired
    private FacturaService service;
    @Autowired
    private FacturaRepository facturaRepository;
    @Autowired
    private ProveedorRepository proveedorRepository;
    @Autowired
    private TransactionTemplate transactionTemplate;

    /** Ids de las facturas que creó la prueba en curso (pueden escribir varios hilos). */
    private final List<Long> creadas = new CopyOnWriteArrayList<>();

    @AfterEach
    void borrarLoCreado() {
        creadas.forEach(facturaRepository::deleteById);
    }

    @Test
    void registrarDejaLaFacturaGuardada() {
        Factura registrada = registrar("PERS-1", new BigDecimal("85000.75"));

        Factura leida = facturaRepository.findById(registrada.getId()).orElseThrow();

        assertThat(leida).isNotSameAs(registrada);
        assertThat(leida.getProveedor().getRazonSocial()).isEqualTo("Harinera del Valle S.A.");
        assertThat(leida.getNumero()).isEqualTo("PERS-1");
        assertThat(leida.getFecha()).isEqualTo(AYER);
        assertThat(leida.getValor()).isEqualByComparingTo("85000.75");
    }

    /** Longitud y precisión no se validan al arrancar: hay que probarlas guardando. */
    @Test
    void guardaYLeeLosValoresLimite() {
        String numero = "PERS-" + "9".repeat(35);
        assertThat(numero).hasSize(40);

        Factura registrada = registrar(numero, new BigDecimal("9999999999.99"));

        Factura leida = facturaRepository.findById(registrada.getId()).orElseThrow();
        assertThat(leida.getNumero()).isEqualTo(numero);
        assertThat(leida.getValor()).isEqualByComparingTo("9999999999.99");
    }

    /** Se salta el servicio a propósito: aquí se prueba el límite de la columna. */
    @Test
    void laColumnaRechazaUnNumeroDe41Caracteres() {
        Proveedor proveedor = proveedorRepository.findById(HARINERA).orElseThrow();
        Factura demasiadoLarga = new Factura(proveedor, "PERS-" + "9".repeat(36), AYER, BigDecimal.ONE);

        assertThatThrownBy(() -> facturaRepository.save(demasiadoLarga))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasStackTraceContaining("Value too long for column");
    }

    /**
     * Dos registros del mismo número a la vez. El primero deja su transacción abierta un
     * momento (500 ms, por debajo de los cerca de 2 s que H2 espera un bloqueo). Sin el
     * bloqueo del proveedor, el segundo no vería esa factura, todavía sin confirmar, y la
     * guardaría repetida. Con el bloqueo, espera y la rechaza.
     */
    @Test
    void dosRegistrosSimultaneosDelMismoNumeroGuardanUnaSola() throws Exception {
        long antes = facturaRepository.count();
        CountDownLatch elPrimeroRegistro = new CountDownLatch(1);
        CountDownLatch elSegundoTermino = new CountDownLatch(1);

        try (ExecutorService hilos = Executors.newFixedThreadPool(2)) {
            Future<?> primero = hilos.submit(() -> transactionTemplate.executeWithoutResult(tx -> {
                registrar("PERS-SIMULTANEA", BigDecimal.TEN);
                elPrimeroRegistro.countDown();
                esperar(elSegundoTermino, 500);
            }));
            Future<?> segundo = hilos.submit(() -> {
                esperar(elPrimeroRegistro, 5_000);
                try {
                    registrar("PERS-SIMULTANEA", BigDecimal.TEN);
                } finally {
                    elSegundoTermino.countDown();
                }
            });

            primero.get(10, TimeUnit.SECONDS);
            assertThatThrownBy(() -> segundo.get(10, TimeUnit.SECONDS))
                    .hasCauseInstanceOf(FacturaDuplicadaException.class);
        }

        assertThat(facturaRepository.count()).isEqualTo(antes + 1);
    }

    private Factura registrar(String numero, BigDecimal valor) {
        Factura factura = service.registrar(HARINERA, numero, AYER, valor);
        creadas.add(factura.getId());
        return factura;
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
