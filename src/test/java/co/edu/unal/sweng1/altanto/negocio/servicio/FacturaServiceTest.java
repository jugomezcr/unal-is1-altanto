package co.edu.unal.sweng1.altanto.negocio.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.edu.unal.sweng1.altanto.negocio.excepcion.FacturaDuplicadaException;
import co.edu.unal.sweng1.altanto.negocio.excepcion.FacturaNoEncontradaException;
import co.edu.unal.sweng1.altanto.negocio.excepcion.ReglaDeNegocioException;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Proveedor;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.FacturaRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.ProveedorRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Prueba de INTEGRACIÓN de CU-05-HU-01: servicio real con H2 cargada con schema.sql y
 * data.sql. {@code @Transactional} deshace lo guardado al terminar cada prueba.
 * En data.sql los proveedores 1 y 2 terminan en "S.A." y el 3 (Colanta) no termina en punto.
 */
@SpringBootTest
@Transactional
class FacturaServiceTest {

    private static final Long HARINERA = 1L;
    private static final Long LEVAPAN = 2L;
    private static final Long COLANTA = 3L;

    private static final LocalDate AYER = LocalDate.now().minusDays(1);
    private static final BigDecimal VALOR = new BigDecimal("150000");

    @Autowired
    private FacturaService service;
    @Autowired
    private FacturaRepository facturaRepository;
    @Autowired
    private ProveedorRepository proveedorRepository;

    @Test
    void registrarGuardaProveedorNumeroFechaYValor() {
        long antes = facturaRepository.count();
        LocalDate hoy = LocalDate.now();

        Factura factura = service.registrar(HARINERA, "  F-100  ", hoy, new BigDecimal("150000.50"));

        Factura guardada = facturaRepository.findById(factura.getId()).orElseThrow();
        assertThat(guardada.getProveedor().getRazonSocial()).isEqualTo("Harinera del Valle S.A.");
        assertThat(guardada.getNumero()).isEqualTo("F-100");
        assertThat(guardada.getFecha()).isEqualTo(hoy);
        assertThat(guardada.getValor()).isEqualByComparingTo("150000.50");
        assertThat(facturaRepository.count()).isEqualTo(antes + 1);
    }

    @Test
    void rechazaNumeroRepetidoDelMismoProveedorConSuMensaje() {
        service.registrar(HARINERA, "F-100", AYER, VALOR);
        service.registrar(COLANTA, "F-100", AYER, VALOR);

        assertThatThrownBy(() -> service.registrar(HARINERA, "F-100", AYER, VALOR))
                .isInstanceOf(FacturaDuplicadaException.class);
        // Con espacios sigue siendo el mismo número. La razón social termina en "S.A.":
        // ese punto cierra la frase, no va otro.
        comprobarRechazo(HARINERA, " F-100 ", AYER, VALOR,
                "Ya existe la factura F-100 de Harinera del Valle S.A.");
        comprobarRechazo(COLANTA, "F-100", AYER, VALOR,
                "Ya existe la factura F-100 de Cooperativa Colanta.");
    }

    @Test
    void admiteElMismoNumeroEnOtroProveedor() {
        long antes = facturaRepository.count();
        service.registrar(HARINERA, "F-100", AYER, VALOR);

        Factura otra = service.registrar(LEVAPAN, "F-100", AYER, VALOR);

        assertThat(otra.getProveedor().getRazonSocial()).isEqualTo("Levapan de Colombia S.A.");
        assertThat(facturaRepository.count()).isEqualTo(antes + 2);
    }

    @Test
    void rechazaValorCero() {
        String mensaje = "El valor debe ser mayor que cero.";
        comprobarRechazo(HARINERA, "F-100", AYER, BigDecimal.ZERO, mensaje);
        comprobarRechazo(HARINERA, "F-100", AYER, new BigDecimal("-1"), mensaje);
    }

    @Test
    void rechazaFechaFutura() {
        comprobarRechazo(HARINERA, "F-100", LocalDate.now().plusDays(1), VALOR,
                "La fecha de la factura no puede ser futura.");
    }

    @Test
    void rechazaProveedorFueraDelCatalogo() {
        Proveedor inactivo = guardarProveedorInactivo();
        String mensaje = "Elija un proveedor del catálogo.";

        comprobarRechazo(999999L, "F-100", AYER, VALOR, mensaje);
        comprobarRechazo(null, "F-100", AYER, VALOR, mensaje);
        comprobarRechazo(inactivo.getId(), "F-100", AYER, VALOR, mensaje);

        assertThat(service.proveedoresActivos()).extracting(Proveedor::getRazonSocial)
                .contains("Harinera del Valle S.A.")
                .doesNotContain(inactivo.getRazonSocial())
                .isSorted();
    }

    @Test
    void rechazaNumeroVacioODeMasDe40Caracteres() {
        comprobarRechazo(HARINERA, null, AYER, VALOR, "Digite el número de la factura.");
        comprobarRechazo(HARINERA, "   ", AYER, VALOR, "Digite el número de la factura.");
        comprobarRechazo(HARINERA, "9".repeat(41), AYER, VALOR,
                "El número admite máximo 40 caracteres.");
    }

    @Test
    void rechazaValorFueraDeFormato() {
        String mensaje = "Máximo 10 enteros y 2 decimales.";
        comprobarRechazo(HARINERA, "F-100", AYER, new BigDecimal("100.005"), mensaje);
        comprobarRechazo(HARINERA, "F-100", AYER, new BigDecimal("10000000000"), mensaje);
    }

    @Test
    void rechazaFechaOValorAusentes() {
        comprobarRechazo(HARINERA, "F-100", null, VALOR, "Digite la fecha de la factura.");
        comprobarRechazo(HARINERA, "F-100", AYER, null, "Digite el valor de la factura.");
    }

    @Test
    void buscarUnaFacturaInexistenteLanzaSuMensaje() {
        assertThatThrownBy(() -> service.buscar(999999L))
                .isInstanceOf(FacturaNoEncontradaException.class)
                .hasMessage("No existe la factura con id 999999.");
    }

    /** El registro se rechaza con ese mensaje exacto y no se guarda ninguna factura. */
    private void comprobarRechazo(Long proveedorId, String numero, LocalDate fecha,
                                  BigDecimal valor, String mensaje) {
        long antes = facturaRepository.count();

        assertThatThrownBy(() -> service.registrar(proveedorId, numero, fecha, valor))
                .isInstanceOf(ReglaDeNegocioException.class)
                .hasMessage(mensaje);

        assertThat(facturaRepository.count()).isEqualTo(antes);
    }

    private Proveedor guardarProveedorInactivo() {
        Proveedor proveedor = new Proveedor();
        proveedor.setNit("900000000-0");
        proveedor.setRazonSocial("Proveedor Inactivo");
        proveedor.setTelefono("3000000000");
        proveedor.setCategoriaSuministro("MATERIA_PRIMA");
        proveedor.setActivo(Boolean.FALSE);
        return proveedorRepository.save(proveedor);
    }
}
