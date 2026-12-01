package co.edu.unal.sweng1.altanto.negocio.servicio;

import co.edu.unal.sweng1.altanto.negocio.dto.FacturaConPagos;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import co.edu.unal.sweng1.altanto.persistencia.entidad.Pago;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.FacturaRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.PagoRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Historial de facturas y pagos por proveedor (CU-05-HU-02).
 *
 * <p>Junta cada factura del proveedor con sus pagos y el total pagado. El saldo no se
 * guarda: {@link FacturaConPagos#saldoPendiente()} lo calcula.</p>
 */
@Service
public class HistorialFacturasService {

    private final FacturaRepository facturaRepository;
    private final PagoRepository pagoRepository;

    /** Spring pasa los repositorios al crear el servicio (inyección por constructor). */
    public HistorialFacturasService(FacturaRepository facturaRepository,
                                    PagoRepository pagoRepository) {
        this.facturaRepository = facturaRepository;
        this.pagoRepository = pagoRepository;
    }

    /**
     * Las facturas del proveedor, de la más reciente a la más antigua, cada una con sus
     * pagos y su total pagado. Sin proveedor, la lista queda vacía.
     */
    @Transactional(readOnly = true)
    public List<FacturaConPagos> consultar(Long proveedorId) {
        if (proveedorId == null) {
            return List.of();
        }
        List<Factura> facturas =
                facturaRepository.findByProveedorIdOrderByFechaDescIdDesc(proveedorId);
        // Una sola consulta de pagos para todo el proveedor; luego se reparten por factura.
        // LinkedHashMap conserva el orden en que vienen (fecha y id ascendentes).
        Map<Long, List<Pago>> pagosPorFactura = pagoRepository
                .findByFacturaProveedorIdOrderByFechaAscIdAsc(proveedorId).stream()
                .collect(Collectors.groupingBy(pago -> pago.getFactura().getId(),
                        LinkedHashMap::new, Collectors.toList()));

        List<FacturaConPagos> historial = new ArrayList<>();
        for (Factura factura : facturas) {
            List<Pago> pagos = pagosPorFactura.getOrDefault(factura.getId(), List.of());
            historial.add(new FacturaConPagos(factura, pagos, totalPagado(pagos)));
        }
        return historial;
    }

    /** La suma de los pagos, con dos decimales como la columna {@code valor}. */
    private BigDecimal totalPagado(List<Pago> pagos) {
        BigDecimal total = BigDecimal.ZERO;
        for (Pago pago : pagos) {
            total = total.add(pago.getValor());
        }
        return total.setScale(2);
    }
}
