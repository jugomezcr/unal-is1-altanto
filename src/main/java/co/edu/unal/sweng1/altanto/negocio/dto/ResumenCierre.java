package co.edu.unal.sweng1.altanto.negocio.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Resultado de calcular el cierre de un mes (CU-06-HU-01). Un {@code record} es una clase
 * de solo datos inmutables (parecido a un {@code dataclass(frozen=True)} de Python).
 *
 * @param mes           mes calculado
 * @param totalVentas   suma de las ventas diarias (reporte Z) del mes
 * @param totalPagos    suma de los pagos a proveedores del mes
 * @param diasSinConciliar días del mes sin conciliación confirmada (aviso para el Administrador)
 */
public record ResumenCierre(YearMonth mes, BigDecimal totalVentas, BigDecimal totalPagos,
                            List<LocalDate> diasSinConciliar) {

    /** Ventas menos pagos; negativo si se pagó más de lo que se vendió. */
    public BigDecimal resultado() {
        return totalVentas.subtract(totalPagos);
    }

    /** {@code true} si hay días sin conciliar y conviene avisar antes de continuar. */
    public boolean tieneDiasSinConciliar() {
        return !diasSinConciliar.isEmpty();
    }
}
