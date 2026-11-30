package co.edu.unal.sweng1.altanto.presentacion.controlador;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import co.edu.unal.sweng1.altanto.negocio.servicio.FacturaService;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.PagoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * Prueba WEB de CU-05-HU-02 (MockMvc simula el navegador). Cada envío lleva los mismos
 * campos que la pantalla: fecha y valor.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PagoControllerTest {

    private static final String HOY = LocalDate.now().toString();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private FacturaService facturaService;
    @Autowired
    private PagoRepository pagoRepository;

    @Test
    void elFormularioMuestraElSaldoYSusCampos() throws Exception {
        Long id = facturaDe100000("PAGO-WEB-1");

        mockMvc.perform(get(rutaPagos(id) + "/nuevo"))
                .andExpect(status().isOk())
                .andExpect(view().name("facturas/pago-nuevo"))
                .andExpect(content().string(containsString("PAGO-WEB-1")))
                .andExpect(content().string(containsString("100000.00")))
                .andExpect(content().string(containsString("name=\"fecha\"")))
                .andExpect(content().string(containsString("name=\"valor\"")));
    }

    /** Criterios 1 y 2: el pago se registra con fecha y valor, ligado a su factura. */
    @Test
    void abonarPorPostMuestraElPagoEnElResumen() throws Exception {
        Long id = facturaDe100000("PAGO-WEB-2");
        mockMvc.perform(get("/facturas/" + id))
                .andExpect(content().string(containsString("Esta factura todavía no tiene pagos.")))
                .andExpect(content().string(containsString(rutaPagos(id) + "/nuevo")));

        MvcResult resultado = mockMvc.perform(envio(id, HOY, "40000.50"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/facturas/" + id))
                .andExpect(flash().attribute("mensaje", "Pago registrado."))
                .andReturn();

        mockMvc.perform(get("/facturas/" + id).flashAttrs(resultado.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pago registrado.")))
                .andExpect(content().string(containsString("<td>" + HOY + "</td>")))
                .andExpect(content().string(containsString("<td>40000.50</td>")))
                .andExpect(content().string(containsString("<td>59999.50</td>")));
    }

    /** Criterio 4: Cancelar es un enlace; abrir el formulario o enviar mal no guarda nada. */
    @Test
    void cancelarOEnviarDatosInvalidosNoGuardaElPago() throws Exception {
        Long id = facturaDe100000("PAGO-WEB-3");
        long antes = pagoRepository.count();

        mockMvc.perform(get(rutaPagos(id) + "/nuevo"))
                .andExpect(content().string(containsString(
                        "<a href=\"/facturas/" + id + "\">Cancelar</a>")));
        mockMvc.perform(envio(id, "", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("facturas/pago-nuevo"))
                .andExpect(model().attributeHasFieldErrors("form", "fecha", "valor"))
                .andExpect(content().string(containsString("Digite la fecha del pago.")))
                .andExpect(content().string(containsString("Digite el valor del pago.")));
        mockMvc.perform(envio(id, HOY, "0"))
                .andExpect(content().string(containsString("El valor debe ser mayor que cero.")));
        mockMvc.perform(envio(id, HOY, "100.005"))
                .andExpect(content().string(containsString("Máximo 10 enteros y 2 decimales.")));

        assertThat(pagoRepository.count()).isEqualTo(antes);
    }

    @Test
    void unaReglaDelServicioVuelveAlFormularioConSuMensaje() throws Exception {
        Long id = facturaDe100000("PAGO-WEB-4");
        mockMvc.perform(envio(id, HOY, "40000"))
                .andExpect(status().is3xxRedirection());
        long antes = pagoRepository.count();

        mockMvc.perform(envio(id, HOY, "70000"))
                .andExpect(status().isOk())
                .andExpect(view().name("facturas/pago-nuevo"))
                .andExpect(content().string(containsString(
                        "El valor del pago supera el saldo pendiente de la factura ($60000.00).")))
                .andExpect(content().string(containsString("value=\"70000\"")));
        mockMvc.perform(envio(id, LocalDate.now().plusDays(1).toString(), "10"))
                .andExpect(content().string(containsString(
                        "La fecha del pago no puede ser futura.")));

        assertThat(pagoRepository.count()).isEqualTo(antes);
    }

    @Test
    void unaFacturaPagadaNoOfreceRegistrarOtroPago() throws Exception {
        Long id = facturaDe100000("PAGO-WEB-5");
        mockMvc.perform(envio(id, HOY, "100000"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/facturas/" + id))
                .andExpect(content().string(containsString("<td>0.00</td>")))
                .andExpect(content().string(not(containsString(rutaPagos(id) + "/nuevo"))));
    }

    @Test
    void unaFacturaInexistenteResponde404() throws Exception {
        mockMvc.perform(get(rutaPagos(999999L) + "/nuevo"))
                .andExpect(status().isNotFound());
        mockMvc.perform(envio(999999L, HOY, "10"))
                .andExpect(status().isNotFound());
        mockMvc.perform(envio(999999L, "", ""))
                .andExpect(status().isNotFound());
    }

    private Long facturaDe100000(String numero) {
        return facturaService.registrar(1L, numero, LocalDate.now().minusDays(1),
                new BigDecimal("100000.00")).getId();
    }

    private static String rutaPagos(Long facturaId) {
        return "/facturas/" + facturaId + "/pagos";
    }

    /** El envío del formulario, con los dos campos de la pantalla. */
    private MockHttpServletRequestBuilder envio(Long facturaId, String fecha, String valor) {
        return post(rutaPagos(facturaId))
                .param("fecha", fecha)
                .param("valor", valor);
    }
}
