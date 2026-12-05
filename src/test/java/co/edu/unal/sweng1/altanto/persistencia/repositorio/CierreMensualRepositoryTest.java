package co.edu.unal.sweng1.altanto.persistencia.repositorio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.edu.unal.sweng1.altanto.persistencia.entidad.CierreMensual;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Pruebas de persistencia para {@link CierreMensualRepository} (CU-06-HU-02):
 * guardado con secuencia, consulta por mes, orden descendente y unicidad por año y mes.
 */
@DataJpaTest
class CierreMensualRepositoryTest {

    @Autowired
    private CierreMensualRepository cierreMensualRepository;

    @Test
    void guardaYConsultaPorAnioYMesIncluyendoResultadoNegativo() {
        CierreMensual guardado = cierreMensualRepository.saveAndFlush(new CierreMensual(
                2026,
                11,
                new BigDecimal("1200000.00"),
                new BigDecimal("1450000.00"),
                new BigDecimal("-250000.00")));

        assertThat(guardado.getId()).isNotNull().isGreaterThanOrEqualTo(100L);
        assertThat(cierreMensualRepository.existsByAnioAndMes(2026, 11)).isTrue();
        assertThat(cierreMensualRepository.existsByAnioAndMes(2026, 12)).isFalse();

        CierreMensual encontrado = cierreMensualRepository.findByAnioAndMes(2026, 11).orElseThrow();
        assertThat(encontrado.getTotalVentas()).isEqualByComparingTo("1200000.00");
        assertThat(encontrado.getTotalPagos()).isEqualByComparingTo("1450000.00");
        assertThat(encontrado.getResultado()).isEqualByComparingTo("-250000.00");
        assertThat(encontrado.getFechaRegistro()).isNotNull();
    }

    @Test
    void listaCierresOrdenadosDelMasRecienteAlMasAntiguo() {
        cierreMensualRepository.saveAndFlush(new CierreMensual(
                2026, 12, new BigDecimal("500000.00"), new BigDecimal("200000.00"), new BigDecimal("300000.00")));
        cierreMensualRepository.saveAndFlush(new CierreMensual(
                2025, 12, new BigDecimal("400000.00"), new BigDecimal("100000.00"), new BigDecimal("300000.00")));

        List<CierreMensual> historial = cierreMensualRepository.findAllByOrderByAnioDescMesDesc();

        assertThat(historial)
                .extracting(c -> c.getAnio() + "-" + c.getMes())
                .containsExactly("2026-12", "2026-10", "2025-12");
    }

    @Test
    void rechazaGuardarDosCierresParaElMismoAnioYMes() {
        cierreMensualRepository.saveAndFlush(new CierreMensual(
                2026, 11, new BigDecimal("100000.00"), new BigDecimal("50000.00"), new BigDecimal("50000.00")));

        CierreMensual duplicado = new CierreMensual(
                2026, 11, new BigDecimal("200000.00"), new BigDecimal("80000.00"), new BigDecimal("120000.00"));

        assertThatThrownBy(() -> cierreMensualRepository.saveAndFlush(duplicado))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
