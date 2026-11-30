package co.edu.unal.sweng1.altanto.negocio.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * La fecha y el valor de un pago, tal como los digitó el Administrador (CU-05). Servirá
 * para registrar el pago inicial junto con la factura.
 *
 * <p>Es un {@code record}: ver {@link InsumoGastado}.</p>
 *
 * @param fecha fecha en que se hizo el pago.
 * @param valor valor pagado, en pesos.
 */
public record DatosPago(LocalDate fecha, BigDecimal valor) {
}
