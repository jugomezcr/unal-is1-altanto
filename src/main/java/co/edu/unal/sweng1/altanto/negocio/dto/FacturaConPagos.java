package co.edu.unal.sweng1.altanto.negocio.dto;

import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Pago;
import java.math.BigDecimal;
import java.util.List;

/**
 * Una factura con sus pagos y el total pagado, para el historial por proveedor
 * (CU-05-HU-02). El saldo no se guarda: se calcula con {@link #saldoPendiente()}.
 *
 * <p>Es un {@code record}: ver {@link InsumoGastado}.</p>
 *
 * @param factura la factura del proveedor.
 * @param pagos sus pagos, del más antiguo al más reciente.
 * @param totalPagado la suma de esos pagos, con dos decimales.
 */
public record FacturaConPagos(Factura factura, List<Pago> pagos, BigDecimal totalPagado) {

    /** El valor de la factura menos sus pagos, con dos decimales. */
    public BigDecimal saldoPendiente() {
        return factura.getValor().subtract(totalPagado).setScale(2);
    }
}
