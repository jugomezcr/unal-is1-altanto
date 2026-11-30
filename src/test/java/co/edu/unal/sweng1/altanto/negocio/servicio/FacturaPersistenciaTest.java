package co.edu.unal.sweng1.altanto.negocio.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Proveedor;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.FacturaRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.ProveedorRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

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

    /** Ids de las facturas que creó la prueba en curso. */
    private final List<Long> creadas = new ArrayList<>();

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

    private Factura registrar(String numero, BigDecimal valor) {
        Factura factura = service.registrar(HARINERA, numero, AYER, valor);
        creadas.add(factura.getId());
        return factura;
    }
}
