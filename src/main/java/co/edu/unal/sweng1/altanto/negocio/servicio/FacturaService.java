package co.edu.unal.sweng1.altanto.negocio.servicio;

import co.edu.unal.sweng1.altanto.negocio.dto.DatosPago;
import co.edu.unal.sweng1.altanto.negocio.excepcion.FacturaDuplicadaException;
import co.edu.unal.sweng1.altanto.negocio.excepcion.FacturaNoEncontradaException;
import co.edu.unal.sweng1.altanto.negocio.excepcion.ReglaDeNegocioException;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Proveedor;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.FacturaRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.ProveedorRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas de CU-05-HU-01: registrar la factura de un proveedor, sola o junto con su pago
 * inicial (CU-05, paso 4 del escenario principal).
 *
 * <p>Las reglas se revisan aquí aunque el formulario ya revise el formato: así se cumplen
 * sin importar quién llame al servicio. Cancelar es no llamar a {@code registrar}.</p>
 */
@Service
public class FacturaService {

    /** Largo de la columna {@code numero} (ver schema.sql). */
    private static final int MAXIMO_NUMERO = 40;

    /** La columna {@code valor} es NUMERIC(12, 2): 10 cifras enteras y 2 decimales. */
    private static final int MAXIMO_ENTEROS = 10;
    private static final int MAXIMO_DECIMALES = 2;

    private final FacturaRepository facturaRepository;
    private final ProveedorRepository proveedorRepository;

    private final PagoService pagoService;

    /** Spring pasa las dependencias al crear el servicio (inyección por constructor). */
    public FacturaService(FacturaRepository facturaRepository,
                          ProveedorRepository proveedorRepository,
                          PagoService pagoService) {
        this.facturaRepository = facturaRepository;
        this.proveedorRepository = proveedorRepository;
        this.pagoService = pagoService;
    }

    /** El catálogo de proveedores que se pueden elegir: los activos, por razón social. */
    @Transactional(readOnly = true)
    public List<Proveedor> proveedoresActivos() {
        return proveedorRepository.findByActivoTrueOrderByRazonSocialAsc();
    }

    /**
     * Confirma la factura: revisa los datos y la guarda. El número se guarda sin espacios
     * al inicio ni al final. Si una regla no se cumple, lanza una
     * {@link ReglaDeNegocioException} y no guarda nada.
     */
    @Transactional
    public Factura registrar(Long proveedorId, String numero, LocalDate fecha, BigDecimal valor) {
        return registrar(proveedorId, numero, fecha, valor, null);
    }

    /**
     * Confirma la factura y, si ya se pagó, su pago inicial; {@code pagoInicial} puede ser
     * {@code null}. Las dos cosas van en la misma transacción: {@code PagoService} se une a
     * ella, así que si el pago no cumple una regla tampoco queda la factura. Por eso aquí no
     * se captura su excepción.
     */
    @Transactional
    public Factura registrar(Long proveedorId, String numero, LocalDate fecha, BigDecimal valor,
                             DatosPago pagoInicial) {
        Proveedor proveedor = proveedorDelCatalogo(proveedorId);
        String numeroLimpio = limpiarNumero(numero);
        validarValor(valor);
        validarFecha(fecha);
        if (facturaRepository.existsByProveedorIdAndNumero(proveedor.getId(), numeroLimpio)) {
            throw new FacturaDuplicadaException(numeroLimpio, proveedor.getRazonSocial());
        }
        Factura factura = facturaRepository.save(
                new Factura(proveedor, numeroLimpio, fecha, valor));
        if (pagoInicial != null) {
            pagoService.registrar(factura.getId(), pagoInicial.fecha(), pagoInicial.valor());
        }
        return factura;
    }

    /** La factura con ese id, o {@link FacturaNoEncontradaException}. */
    @Transactional(readOnly = true)
    public Factura buscar(Long id) {
        return facturaRepository.findById(id)
                .orElseThrow(() -> new FacturaNoEncontradaException(id));
    }

    /**
     * El proveedor con ese id, si existe y está activo; si no, error de negocio.
     *
     * <p>Además bloquea su fila hasta que termine el registro. Así, dos registros del mismo
     * proveedor van uno después del otro, y el segundo ya ve la factura del primero cuando
     * revisa si el número está repetido. Sin esto, dos envíos a la vez podían pasar la
     * revisión y dejar la factura guardada dos veces.</p>
     */
    private Proveedor proveedorDelCatalogo(Long proveedorId) {
        // Sin id no hay nada que buscar.
        Proveedor proveedor = proveedorId == null
                ? null : proveedorRepository.findWithLockById(proveedorId).orElse(null);
        if (proveedor == null || !Boolean.TRUE.equals(proveedor.getActivo())) {
            throw new ReglaDeNegocioException("Elija un proveedor del catálogo.");
        }
        return proveedor;
    }

    /** El número sin espacios sobrantes; no puede quedar vacío ni pasar de 40 caracteres. */
    private String limpiarNumero(String numero) {
        String limpio = numero == null ? "" : numero.trim();
        if (limpio.isEmpty()) {
            throw new ReglaDeNegocioException("Digite el número de la factura.");
        }
        if (limpio.length() > MAXIMO_NUMERO) {
            throw new ReglaDeNegocioException("El número admite máximo 40 caracteres.");
        }
        return limpio;
    }

    private void validarValor(BigDecimal valor) {
        if (valor == null) {
            throw new ReglaDeNegocioException("Digite el valor de la factura.");
        }
        if (valor.signum() <= 0) {
            throw new ReglaDeNegocioException("El valor debe ser mayor que cero.");
        }
        // En un BigDecimal, scale() son las cifras decimales y precision() - scale(), las
        // enteras. Un valor que no quepa en la columna fallaría al guardarse en la base.
        if (valor.scale() > MAXIMO_DECIMALES
                || valor.precision() - valor.scale() > MAXIMO_ENTEROS) {
            throw new ReglaDeNegocioException("Máximo 10 enteros y 2 decimales.");
        }
    }

    private void validarFecha(LocalDate fecha) {
        if (fecha == null) {
            throw new ReglaDeNegocioException("Digite la fecha de la factura.");
        }
        if (fecha.isAfter(LocalDate.now())) {
            throw new ReglaDeNegocioException("La fecha de la factura no puede ser futura.");
        }
    }
}
