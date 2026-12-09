package co.edu.unal.sweng1.altanto.persistencia.repositorio;

import static org.assertj.core.api.Assertions.assertThat;

import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Pago;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Proveedor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

/**
 * Prueba de la consulta derivada de {@link PagoRepository} que usa el historial
 * (CU-05-HU-02): los pagos de todas las facturas de un proveedor, sin los de otros.
 *
 * <p>{@code @DataJpaTest}: arranca solo la parte de base de datos; deshace los cambios al
 * terminar cada prueba.</p>
 */
@DataJpaTest
class PagoRepositoryTest {

    @Autowired
    private PagoRepository pagoRepository;
    @Autowired
    private FacturaRepository facturaRepository;
    @Autowired
    private ProveedorRepository proveedorRepository;

    @Test
    void encuentraSoloLosPagosDelProveedorOrdenadosPorFecha() {
        Proveedor harinera = proveedorRepository.findById(1L).orElseThrow();
        Proveedor levapan = proveedorRepository.findById(2L).orElseThrow();
        LocalDate hoy = LocalDate.now();

        Factura primera = facturaRepository.save(new Factura(
                harinera, "HIST-P1", hoy.minusDays(2), new BigDecimal("100000.00")));
        Factura segunda = facturaRepository.save(new Factura(
                harinera, "HIST-P2", hoy.minusDays(1), new BigDecimal("50000.00")));
        Factura deOtroProveedor = facturaRepository.save(new Factura(
                levapan, "HIST-P3", hoy, new BigDecimal("70000.00")));

        pagoRepository.save(new Pago(primera, hoy.minusDays(1), new BigDecimal("30000.00")));
        pagoRepository.save(new Pago(primera, hoy.minusDays(2), new BigDecimal("10000.00")));
        pagoRepository.save(new Pago(segunda, hoy, new BigDecimal("5000.00")));
        pagoRepository.save(new Pago(deOtroProveedor, hoy, new BigDecimal("9000.00")));

        List<Pago> pagos = pagoRepository.findByFacturaProveedorIdOrderByFechaAscIdAsc(1L);

        assertThat(pagos).hasSize(3);
        assertThat(pagos)
                .extracting(pago -> pago.getFactura().getNumero())
                .containsExactly("HIST-P1", "HIST-P1", "HIST-P2");
        assertThat(pagos)
                .extracting(pago -> pago.getValor().toPlainString())
                .containsExactly("10000.00", "30000.00", "5000.00");
    }

    @Test
    void sumaPagosDentroDelRangoYDevuelveCeroSiNoHay() {
        Proveedor harinera = proveedorRepository.findById(1L).orElseThrow();
        Factura factura = facturaRepository.save(new Factura(
                harinera, "CIERRE-P1", LocalDate.of(2025, 3, 30), new BigDecimal("900000.00")));

        pagoRepository.save(new Pago(factura, LocalDate.of(2025, 3, 31), new BigDecimal("50000.00")));
        pagoRepository.save(new Pago(factura, LocalDate.of(2025, 4, 1), new BigDecimal("110000.25")));
        pagoRepository.save(new Pago(factura, LocalDate.of(2025, 4, 30), new BigDecimal("89999.75")));
        pagoRepository.save(new Pago(factura, LocalDate.of(2025, 5, 1), new BigDecimal("40000.00")));

        assertThat(pagoRepository.sumarPagosEntre(
                LocalDate.of(2025, 4, 1), LocalDate.of(2025, 4, 30)))
                .isEqualByComparingTo("200000.00");
        assertThat(pagoRepository.sumarPagosEntre(
                LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31)))
                .isEqualByComparingTo("0");
    }
}
