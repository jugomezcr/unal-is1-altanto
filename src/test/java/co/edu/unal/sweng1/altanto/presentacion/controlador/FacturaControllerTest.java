package co.edu.unal.sweng1.altanto.presentacion.controlador;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import co.edu.unal.sweng1.altanto.persistencia.repositorio.FacturaRepository;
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
 * Prueba WEB de CU-05-HU-01 (MockMvc simula el navegador). Cada envío lleva los mismos
 * campos que la pantalla: proveedorId, numero, fecha y valor.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FacturaControllerTest {

    private static final String HARINERA = "1";
    private static final String AYER = LocalDate.now().minusDays(1).toString();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private FacturaRepository facturaRepository;

    /** Criterio 1: elegir un proveedor del catálogo y digitar número, fecha y valor. */
    @Test
    void elFormularioListaLosProveedoresDelCatalogo() throws Exception {
        mockMvc.perform(get("/facturas/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("facturas/nueva"))
                .andExpect(content().string(containsString("Harinera del Valle S.A.")))
                .andExpect(content().string(containsString("Levapan de Colombia S.A.")))
                .andExpect(content().string(containsString("Cooperativa Colanta")))
                .andExpect(content().string(containsString("name=\"proveedorId\"")))
                .andExpect(content().string(containsString("name=\"numero\"")))
                .andExpect(content().string(containsString("name=\"fecha\"")))
                .andExpect(content().string(containsString("name=\"valor\"")));
    }

    /** Criterio 2: al confirmar, queda registrada con proveedor, número, fecha y valor. */
    @Test
    void registrarPorPostMuestraElResumenConSuMensaje() throws Exception {
        long antes = facturaRepository.count();

        MvcResult resultado = mockMvc.perform(envio(HARINERA, "F-WEB-1", AYER, "150000.50"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/facturas/*"))
                .andExpect(flash().attribute("mensaje", "Factura registrada."))
                .andReturn();
        String resumen = resultado.getResponse().getRedirectedUrl();

        // MockMvc no conserva el flash entre peticiones: hay que pasárselo a la siguiente.
        mockMvc.perform(get(resumen).flashAttrs(resultado.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(view().name("facturas/resumen"))
                .andExpect(content().string(containsString("Factura registrada.")))
                .andExpect(content().string(containsString("Harinera del Valle S.A.")))
                .andExpect(content().string(containsString("F-WEB-1")))
                .andExpect(content().string(containsString(AYER)))
                .andExpect(content().string(containsString("150000.50")));
        // Sin el flash no aparece: la comprobación de arriba sí depende del mensaje.
        mockMvc.perform(get(resumen))
                .andExpect(content().string(not(containsString("Factura registrada."))));

        assertThat(facturaRepository.count()).isEqualTo(antes + 1);
    }

    /** Criterio 3: Cancelar es un enlace; abrir el formulario o enviar mal no guarda nada. */
    @Test
    void cancelarOEnviarDatosInvalidosNoGuardaNada() throws Exception {
        long antes = facturaRepository.count();

        mockMvc.perform(get("/facturas/nueva"))
                .andExpect(content().string(containsString("<a href=\"/facturas\">Cancelar</a>")));
        mockMvc.perform(envio(HARINERA, "9".repeat(41), AYER, "1000"))
                .andExpect(status().isOk())
                .andExpect(view().name("facturas/nueva"))
                .andExpect(model().attributeHasFieldErrors("form", "numero"))
                .andExpect(content().string(containsString("El número admite máximo 40 caracteres.")));

        assertThat(facturaRepository.count()).isEqualTo(antes);
    }

    @Test
    void losDatosVaciosOMalFormadosMarcanCadaCampo() throws Exception {
        long antes = facturaRepository.count();

        mockMvc.perform(envio("", "", "", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("facturas/nueva"))
                .andExpect(model().attributeHasFieldErrors("form",
                        "proveedorId", "numero", "fecha", "valor"))
                .andExpect(content().string(containsString("Elija el proveedor.")))
                .andExpect(content().string(containsString("Digite el número de la factura.")))
                .andExpect(content().string(containsString("Digite la fecha de la factura.")))
                .andExpect(content().string(containsString("Digite el valor de la factura.")));
        mockMvc.perform(envio(HARINERA, "F-WEB-1", AYER, "0"))
                .andExpect(model().attributeHasFieldErrors("form", "valor"))
                .andExpect(content().string(containsString("El valor debe ser mayor que cero.")));
        mockMvc.perform(envio(HARINERA, "F-WEB-1", AYER, "100.005"))
                .andExpect(model().attributeHasFieldErrors("form", "valor"))
                .andExpect(content().string(containsString("Máximo 10 enteros y 2 decimales.")));

        assertThat(facturaRepository.count()).isEqualTo(antes);
    }

    @Test
    void unaReglaDelServicioVuelveAlFormularioConSuMensaje() throws Exception {
        mockMvc.perform(envio(HARINERA, "F-WEB-2", AYER, "1000"))
                .andExpect(status().is3xxRedirection());
        long antes = facturaRepository.count();

        mockMvc.perform(envio(HARINERA, "F-WEB-2", AYER, "2500"))
                .andExpect(status().isOk())
                .andExpect(view().name("facturas/nueva"))
                .andExpect(model().attribute("error",
                        "Ya existe la factura F-WEB-2 de Harinera del Valle S.A."))
                .andExpect(content().string(containsString(
                        "Ya existe la factura F-WEB-2 de Harinera del Valle S.A.")))
                // Conserva lo digitado y vuelve a traer el catálogo.
                .andExpect(content().string(containsString("value=\"F-WEB-2\"")))
                .andExpect(content().string(containsString("value=\"2500\"")))
                .andExpect(content().string(containsString("Levapan de Colombia S.A.")));

        assertThat(facturaRepository.count()).isEqualTo(antes);
    }

    @Test
    void elResumenDeUnaFacturaInexistenteResponde404() throws Exception {
        mockMvc.perform(get("/facturas/999999"))
                .andExpect(status().isNotFound());
    }

    /** El envío del formulario, con los cuatro campos de la pantalla. */
    private MockHttpServletRequestBuilder envio(String proveedorId, String numero,
                                                String fecha, String valor) {
        return post("/facturas")
                .param("proveedorId", proveedorId)
                .param("numero", numero)
                .param("fecha", fecha)
                .param("valor", valor);
    }
}
