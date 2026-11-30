package co.edu.unal.sweng1.altanto.presentacion.controlador;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import co.edu.unal.sweng1.altanto.persistencia.repositorio.FacturaRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.PagoRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** Prueba WEB del pago inicial (CU-05, paso 4): se confirma junto con la factura. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PagoInicialControllerTest {

    private static final String HOY = LocalDate.now().toString();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private FacturaRepository facturaRepository;
    @Autowired
    private PagoRepository pagoRepository;

    @Test
    void elFormularioOfreceElPagoInicial() throws Exception {
        mockMvc.perform(get("/facturas/nueva"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pago inicial (opcional)")))
                .andExpect(content().string(containsString("name=\"fechaPago\"")))
                .andExpect(content().string(containsString("name=\"valorPago\"")));
    }

    @Test
    void unSoloPostGuardaFacturaYPago() throws Exception {
        long facturasAntes = facturaRepository.count();
        long pagosAntes = pagoRepository.count();

        MvcResult resultado = mockMvc.perform(envio("INICIAL-WEB-1", HOY, "40000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/facturas/*"))
                .andExpect(flash().attribute("mensaje", "Factura y pago registrados."))
                .andReturn();

        mockMvc.perform(get(resultado.getResponse().getRedirectedUrl())
                        .flashAttrs(resultado.getFlashMap()))
                .andExpect(content().string(containsString("Factura y pago registrados.")))
                .andExpect(content().string(containsString("<td>60000.00</td>")));
        assertThat(facturaRepository.count()).isEqualTo(facturasAntes + 1);
        assertThat(pagoRepository.count()).isEqualTo(pagosAntes + 1);
    }

    @Test
    void unPagoInicialAMediasNoGuardaNada() throws Exception {
        long facturasAntes = facturaRepository.count();
        long pagosAntes = pagoRepository.count();
        String mensaje = "Para registrar un pago inicial digite la fecha y el valor, "
                + "o deje ambos vacíos.";

        mockMvc.perform(envio("INICIAL-WEB-2", HOY, ""))
                .andExpect(view().name("facturas/nueva"))
                .andExpect(model().attributeHasFieldErrors("form", "pagoInicialCompleto"))
                .andExpect(content().string(containsString(mensaje)));
        mockMvc.perform(envio("INICIAL-WEB-2", "", "40000"))
                .andExpect(view().name("facturas/nueva"))
                .andExpect(content().string(containsString(mensaje)));

        assertThat(facturaRepository.count()).isEqualTo(facturasAntes);
        assertThat(pagoRepository.count()).isEqualTo(pagosAntes);
    }

    /** El envío del formulario, con los seis campos de la pantalla. */
    private MockHttpServletRequestBuilder envio(String numero, String fechaPago,
                                                String valorPago) {
        return post("/facturas")
                .param("proveedorId", "1")
                .param("numero", numero)
                .param("fecha", HOY)
                .param("valor", "100000")
                .param("fechaPago", fechaPago)
                .param("valorPago", valorPago);
    }
}
