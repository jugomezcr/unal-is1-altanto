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

import co.edu.unal.sweng1.altanto.persistencia.entidad.ConciliacionDiaria;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Pago;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Proveedor;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.CierreMensualRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.ConciliacionRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.FacturaRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.PagoRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.ProveedorRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pruebas web MockMvc de {@link CierreMensualController} (CU-06-HU-01 y CU-06-HU-02):
 * formulario, cálculo con aviso de días sin conciliar, cancelación, confirmación,
 * rechazo de meses sin terminar o ya cerrados e historial.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CierreMensualControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private CierreMensualRepository cierreMensualRepository;
    @Autowired
    private ConciliacionRepository conciliacionRepository;
    @Autowired
    private ProveedorRepository proveedorRepository;
    @Autowired
    private FacturaRepository facturaRepository;
    @Autowired
    private PagoRepository pagoRepository;

    @Test
    void formularioMuestraSelectorConLosDoceMesesEnEspanol() throws Exception {
        mockMvc.perform(get("/cierre"))
                .andExpect(status().isOk())
                .andExpect(view().name("cierre/formulario"))
                .andExpect(model().attributeExists("form", "meses"))
                .andExpect(content().string(containsString("enero")))
                .andExpect(content().string(containsString("noviembre")))
                .andExpect(content().string(containsString("diciembre")));
    }

    @Test
    void calcularMuestraResumenConAvisoYCancelarNoGuardaNada() throws Exception {
        guardarConciliacion(LocalDate.of(2025, 4, 10), "500000.00", true);
        guardarConciliacion(LocalDate.of(2025, 4, 11), "999999.00", false);

        Proveedor proveedor = proveedorRepository.findById(1L).orElseThrow();
        Factura factura = facturaRepository.save(new Factura(
                proveedor, "WEB-C6-1", LocalDate.of(2025, 4, 5), new BigDecimal("300000.00")));
        pagoRepository.save(new Pago(factura, LocalDate.of(2025, 4, 12), new BigDecimal("200000.00")));

        long antes = cierreMensualRepository.count();

        mockMvc.perform(post("/cierre/calcular")
                        .param("anio", "2025")
                        .param("mes", "4"))
                .andExpect(status().isOk())
                .andExpect(view().name("cierre/resumen"))
                .andExpect(content().string(containsString("2025-abril")))
                .andExpect(content().string(containsString("500000.00")))
                .andExpect(content().string(containsString("200000.00")))
                .andExpect(content().string(containsString("300000.00")))
                .andExpect(content().string(containsString("Días sin conciliar:")))
                .andExpect(content().string(containsString("2025-04-11")))
                .andExpect(content().string(containsString("<a href=\"/cierre\">Cancelar</a>")));

        assertThat(cierreMensualRepository.count()).isEqualTo(antes);
    }

    @Test
    void calcularSinDiasFaltantesOmiteElAviso() throws Exception {
        YearMonth febrero2025 = YearMonth.of(2025, 2);
        for (int dia = 1; dia <= febrero2025.lengthOfMonth(); dia++) {
            guardarConciliacion(febrero2025.atDay(dia), "10000.00", true);
        }

        mockMvc.perform(post("/cierre/calcular")
                        .param("anio", "2025")
                        .param("mes", "2"))
                .andExpect(status().isOk())
                .andExpect(view().name("cierre/resumen"))
                .andExpect(content().string(containsString("2025-febrero")))
                .andExpect(content().string(containsString("280000.00")))
                .andExpect(content().string(not(containsString("Días sin conciliar"))));
    }

    @Test
    void calcularRechazaCamposVaciosOFueraDeRango() throws Exception {
        long antes = cierreMensualRepository.count();

        mockMvc.perform(post("/cierre/calcular")
                        .param("anio", "")
                        .param("mes", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("cierre/formulario"))
                .andExpect(model().attributeHasFieldErrors("form", "anio", "mes"))
                .andExpect(content().string(containsString("Digite el año.")))
                .andExpect(content().string(containsString("Elija el mes.")));

        mockMvc.perform(post("/cierre/calcular")
                        .param("anio", "1899")
                        .param("mes", "13"))
                .andExpect(status().isOk())
                .andExpect(view().name("cierre/formulario"))
                .andExpect(model().attributeHasFieldErrors("form", "anio", "mes"));

        assertThat(cierreMensualRepository.count()).isEqualTo(antes);
    }

    @Test
    void calcularRechazaMesEnCursoYMesFuturo() throws Exception {
        YearMonth ahora = YearMonth.now();
        YearMonth futuro = ahora.plusMonths(1);

        mockMvc.perform(post("/cierre/calcular")
                        .param("anio", String.valueOf(ahora.getYear()))
                        .param("mes", String.valueOf(ahora.getMonthValue())))
                .andExpect(status().isOk())
                .andExpect(view().name("cierre/formulario"))
                .andExpect(model().attributeExists("error"))
                .andExpect(content().string(containsString("todavía no ha terminado")));

        mockMvc.perform(post("/cierre/calcular")
                        .param("anio", String.valueOf(futuro.getYear()))
                        .param("mes", String.valueOf(futuro.getMonthValue())))
                .andExpect(status().isOk())
                .andExpect(view().name("cierre/formulario"))
                .andExpect(model().attributeExists("error"))
                .andExpect(content().string(containsString("todavía no ha terminado")));
    }

    @Test
    void confirmarGuardaElCierreYRedirigeAlHistorial() throws Exception {
        guardarConciliacion(LocalDate.of(2025, 4, 15), "420000.00", true);
        long antes = cierreMensualRepository.count();

        MvcResult resultado = mockMvc.perform(post("/cierre/confirmar")
                        .param("anio", "2025")
                        .param("mes", "4"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cierre/historial"))
                .andExpect(flash().attribute("mensaje", "Cierre de 2025-abril confirmado."))
                .andReturn();

        assertThat(cierreMensualRepository.count()).isEqualTo(antes + 1);

        mockMvc.perform(get("/cierre/historial").flashAttrs(resultado.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(view().name("cierre/historial"))
                .andExpect(content().string(containsString("Cierre de 2025-abril confirmado.")))
                .andExpect(content().string(containsString("2025-abril")))
                .andExpect(content().string(containsString("420000.00")));
    }

    @Test
    void confirmarRechazaMesYaCerradoSinDuplicar() throws Exception {
        long antes = cierreMensualRepository.count();

        mockMvc.perform(post("/cierre/confirmar")
                        .param("anio", "2026")
                        .param("mes", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("cierre/formulario"))
                .andExpect(model().attributeExists("error"))
                .andExpect(content().string(containsString("ya está cerrado")));

        assertThat(cierreMensualRepository.count()).isEqualTo(antes);
    }

    @Test
    void confirmarRechazaDatosInvalidosYMesEnCurso() throws Exception {
        YearMonth ahora = YearMonth.now();
        long antes = cierreMensualRepository.count();

        mockMvc.perform(post("/cierre/confirmar")
                        .param("anio", "")
                        .param("mes", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("cierre/formulario"))
                .andExpect(model().attributeHasFieldErrors("form", "anio", "mes"));

        mockMvc.perform(post("/cierre/confirmar")
                        .param("anio", String.valueOf(ahora.getYear()))
                        .param("mes", String.valueOf(ahora.getMonthValue())))
                .andExpect(status().isOk())
                .andExpect(view().name("cierre/formulario"))
                .andExpect(model().attributeExists("error"));

        assertThat(cierreMensualRepository.count()).isEqualTo(antes);
    }

    @Test
    void historialMuestraCierresDelMasRecienteAlMasAntiguo() throws Exception {
        mockMvc.perform(post("/cierre/confirmar")
                        .param("anio", "2025")
                        .param("mes", "4"))
                .andExpect(status().is3xxRedirection());

        MvcResult historial = mockMvc.perform(get("/cierre/historial"))
                .andExpect(status().isOk())
                .andExpect(view().name("cierre/historial"))
                .andExpect(content().string(containsString("2026-octubre")))
                .andExpect(content().string(containsString("2025-abril")))
                .andReturn();

        String html = historial.getResponse().getContentAsString();
        assertThat(html.indexOf("2026-octubre")).isLessThan(html.indexOf("2025-abril"));
    }

    private void guardarConciliacion(LocalDate fecha, String venta, boolean confirmada) {
        ConciliacionDiaria conciliacion = new ConciliacionDiaria();
        conciliacion.setFechaConciliacion(fecha);
        conciliacion.setTotalVentaReporteZ(new BigDecimal(venta));
        if (confirmada) {
            conciliacion.confirmar();
        }
        conciliacionRepository.save(conciliacion);
    }
}
