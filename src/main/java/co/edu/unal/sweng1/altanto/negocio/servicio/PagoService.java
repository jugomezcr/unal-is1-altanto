package co.edu.unal.sweng1.altanto.negocio.servicio;

import co.edu.unal.sweng1.altanto.negocio.excepcion.FacturaNoEncontradaException;
import co.edu.unal.sweng1.altanto.negocio.excepcion.ReglaDeNegocioException;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Pago;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.FacturaRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.PagoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas de CU-05-HU-02: registrar los pagos de una factura y calcular lo que falta.
 *
 * <p>Una factura admite varios pagos, pero juntos no pueden superar su valor. La fecha
 * del pago no puede ser futura; sí puede ser anterior a la de la factura (anticipo).
 * Cancelar es no llamar a {@code registrar}.</p>
 */
@Service
public class PagoService {

    /** La columna {@code valor} es NUMERIC(12, 2): 10 cifras enteras y 2 decimales. */
    private static final int MAXIMO_ENTEROS = 10;
    private static final int MAXIMO_DECIMALES = 2;

    private final PagoRepository pagoRepository;
    private final FacturaRepository facturaRepository;

    /** Spring pasa los repositorios al crear el servicio (inyección por constructor). */
    public PagoService(PagoRepository pagoRepository, FacturaRepository facturaRepository) {
        this.pagoRepository = pagoRepository;
        this.facturaRepository = facturaRepository;
    }

    /**
     * Registra un pago sobre una factura. Si una regla no se cumple, lanza una
     * {@link ReglaDeNegocioException} y no guarda nada.
     *
     * <p>Primero bloquea la fila de la factura hasta terminar. Así, dos pagos de la misma
     * factura van uno después del otro, y el segundo calcula el saldo contando el primero.
     * Sin esto, dos envíos a la vez podrían ver el mismo saldo y superarlo entre ambos.</p>
     */
    @Transactional
    public Pago registrar(Long facturaId, LocalDate fecha, BigDecimal valor) {
        Factura factura = facturaRepository.findWithLockById(facturaId)
                .orElseThrow(() -> new FacturaNoEncontradaException(facturaId));
        validarValor(valor);
        validarFecha(fecha);
        validarSaldo(factura, valor);
        return pagoRepository.save(new Pago(factura, fecha, valor));
    }

    /** Los pagos de una factura, del más antiguo al más reciente. */
    @Transactional(readOnly = true)
    public List<Pago> pagosDeFactura(Long facturaId) {
        return pagoRepository.findByFacturaIdOrderByFechaAscIdAsc(facturaId);
    }

    /** El valor de la factura menos sus pagos, con dos decimales. No se guarda: se calcula. */
    @Transactional(readOnly = true)
    public BigDecimal saldoPendiente(Long facturaId) {
        Factura factura = facturaRepository.findById(facturaId)
                .orElseThrow(() -> new FacturaNoEncontradaException(facturaId));
        return saldoDe(factura);
    }

    private BigDecimal saldoDe(Factura factura) {
        BigDecimal saldo = factura.getValor();
        for (Pago pago : pagoRepository.findByFacturaIdOrderByFechaAscIdAsc(factura.getId())) {
            // BigDecimal no cambia: subtract devuelve un número nuevo.
            saldo = saldo.subtract(pago.getValor());
        }
        return saldo.setScale(MAXIMO_DECIMALES);
    }

    private void validarValor(BigDecimal valor) {
        if (valor == null) {
            throw new ReglaDeNegocioException("Digite el valor del pago.");
        }
        if (valor.signum() <= 0) {
            throw new ReglaDeNegocioException("El valor debe ser mayor que cero.");
        }
        // scale() son las cifras decimales y precision() - scale(), las enteras.
        if (valor.scale() > MAXIMO_DECIMALES
                || valor.precision() - valor.scale() > MAXIMO_ENTEROS) {
            throw new ReglaDeNegocioException("Máximo 10 enteros y 2 decimales.");
        }
    }

    private void validarFecha(LocalDate fecha) {
        if (fecha == null) {
            throw new ReglaDeNegocioException("Digite la fecha del pago.");
        }
        if (fecha.isAfter(LocalDate.now())) {
            throw new ReglaDeNegocioException("La fecha del pago no puede ser futura.");
        }
    }

    /** {@code compareTo} compara el número sin importar cuántos decimales traiga escritos. */
    private void validarSaldo(Factura factura, BigDecimal valor) {
        BigDecimal saldo = saldoDe(factura);
        if (valor.compareTo(saldo) > 0) {
            throw new ReglaDeNegocioException(
                    "El valor del pago supera el saldo pendiente de la factura ($"
                            + saldo.toPlainString() + ").");
        }
    }
}
