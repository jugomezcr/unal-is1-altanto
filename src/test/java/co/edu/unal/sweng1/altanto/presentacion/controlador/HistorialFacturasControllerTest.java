package co.edu.unal.sweng1.altanto.presentacion.controlador;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import co.edu.unal.sweng1.altanto.negocio.servicio.FacturaService;
import co.edu.unal.sweng1.altanto.negocio.servicio.PagoService;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Prueba WEB del historial (CU-05-HU-02). Sin proveedor solo se ve el selector; con
 * proveedor, sus facturas con pagos, total pagado y saldo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class HistorialFacturasControllerTest {

    private static final String HARINERA = "1";
    private static final String POSTOBON = "4";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private FacturaService facturaService;
    @Autowired
    private PagoService pagoService;

    /** Sin proveedor: catálogo para elegir y ningún historial. */
    @Test
    void sinProveedorMuestraSoloElSelector() throws Exception {
        mockMvc.perform(get("/facturas"))
                .andExpect(status().isOk())
                .andExpect(view().name("facturas/historial"))
                .andExpect(content().string(containsString("name=\"proveedorId\"")))
                .andExpect(content().string(containsString("Harinera del Valle S.A.")))
                .andExpect(content().string(containsString("Levapan de Colombia S.A.")))
                .andExpect(content().string(not(containsString("Total pagado"))))
                .andExpect(content().string(not(
                        containsString("Este proveedor no tiene facturas registradas."))));
    }

    /** Con proveedor: solo sus facturas, con pagos, total y saldo. */
    @Test
    void filtraPorProveedorYMuestraSusFacturasYPagos() throws Exception {
        LocalDate hoy = LocalDate.now();
        Factura factura = facturaService.registrar(
                Long.valueOf(HARINERA), "HIST-WEB-1", hoy.minusDays(1),
                new BigDecimal("100000.00"));
        pagoService.registrar(factura.getId(), hoy, new BigDecimal("25000.00"));

        mockMvc.perform(get("/facturas").param("proveedorId", HARINERA))
                .andExpect(status().isOk())
                .andExpect(view().name("facturas/historial"))
                .andExpect(content().string(containsString(
                        "Historial de Harinera del Valle S.A.")))
                .andExpect(content().string(containsString("HIST-WEB-1")))
                .andExpect(content().string(containsString("25000.00")))
                .andExpect(content().string(containsString("75000.00")))
                .andExpect(content().string(containsString("Ver resumen")))
                .andExpect(content().string(containsString("Registrar pago")));
    }

    /** Un proveedor sin facturas muestra el mensaje exacto. */
    @Test
    void unProveedorSinFacturasMuestraElMensajeExacto() throws Exception {
        mockMvc.perform(get("/facturas").param("proveedorId", POSTOBON))
                .andExpect(status().isOk())
                .andExpect(view().name("facturas/historial"))
                .andExpect(content().string(containsString(
                        "Este proveedor no tiene facturas registradas.")));
    }
}
