package co.edu.unal.sweng1.altanto.negocio.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import co.edu.unal.sweng1.altanto.negocio.dto.DatosPago;
import co.edu.unal.sweng1.altanto.negocio.excepcion.ReglaDeNegocioException;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.FacturaRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.PagoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/**
 * La factura y su pago inicial se guardan juntos o no se guarda ninguno. NO lleva
 * {@code @Transactional}: con él, el servicio se uniría a la transacción de la prueba y no
 * se vería si la suya funciona. Al terminar se borra lo que quedó guardado.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PagoInicialTransaccionTest {

    private static final Long HARINERA = 1L;
    private static final LocalDate HOY = LocalDate.now();
    private static final BigDecimal VALOR = new BigDecimal("100000");

    @Autowired
    private FacturaService service;
    @Autowired
    private FacturaRepository facturaRepository;
    @Autowired
    private PagoRepository pagoRepository;
    @Autowired
    private MockMvc mockMvc;

    private final List<Long> facturasCreadas = new ArrayList<>();

    @AfterEach
    void borrarLoCreado() {
        for (Long id : facturasCreadas) {
            pagoRepository.deleteAll(pagoRepository.findByFacturaIdOrderByFechaAscIdAsc(id));
            facturaRepository.deleteById(id);
        }
    }

    @Test
    void siElPagoInicialFallaNoSeGuardaLaFactura() {
        long facturasAntes = facturaRepository.count();
        long pagosAntes = pagoRepository.count();

        assertThatThrownBy(() -> service.registrar(HARINERA, "INICIAL-1", HOY, VALOR,
                new DatosPago(HOY, new BigDecimal("100000.01"))))
                .isInstanceOf(ReglaDeNegocioException.class)
                .hasMessage(
                        "El valor del pago supera el saldo pendiente de la factura ($100000.00).");

        assertThat(facturaRepository.count()).isEqualTo(facturasAntes);
        assertThat(pagoRepository.count()).isEqualTo(pagosAntes);
    }

    @Test
    void registrarConPagoInicialGuardaAmbos() {
        Factura factura = service.registrar(HARINERA, "INICIAL-2", HOY, VALOR,
                new DatosPago(HOY, new BigDecimal("40000")));
        facturasCreadas.add(factura.getId());

        assertThat(facturaRepository.findById(factura.getId())).isPresent();
        assertThat(pagoRepository.findByFacturaIdOrderByFechaAscIdAsc(factura.getId()))
                .singleElement()
                .satisfies(pago -> assertThat(pago.getValor()).isEqualByComparingTo("40000"));
    }

    /** Lo mismo desde la pantalla: vuelve el formulario con lo digitado y no guarda nada. */
    @Test
    void siElPagoFallaDesdeElFormularioNoSeGuardaNada() throws Exception {
        long facturasAntes = facturaRepository.count();
        long pagosAntes = pagoRepository.count();

        mockMvc.perform(post("/facturas")
                        .param("proveedorId", "1")
                        .param("numero", "INICIAL-3")
                        .param("fecha", HOY.toString())
                        .param("valor", "100000")
                        .param("fechaPago", HOY.plusDays(1).toString())
                        .param("valorPago", "40000"))
                .andExpect(status().isOk())
                .andExpect(view().name("facturas/nueva"))
                .andExpect(content().string(containsString(
                        "La fecha del pago no puede ser futura.")))
                .andExpect(content().string(containsString("value=\"INICIAL-3\"")))
                .andExpect(content().string(containsString("value=\"40000\"")));

        assertThat(facturaRepository.count()).isEqualTo(facturasAntes);
        assertThat(pagoRepository.count()).isEqualTo(pagosAntes);
    }
}
