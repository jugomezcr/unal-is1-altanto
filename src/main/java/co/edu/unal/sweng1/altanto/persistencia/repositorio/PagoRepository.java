package co.edu.unal.sweng1.altanto.persistencia.repositorio;

import co.edu.unal.sweng1.altanto.persistencia.entidad.Pago;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la tabla {@code pagos} (CU-05-HU-02).
 * Ver {@link ConciliacionRepository} para entender las consultas derivadas.
 */
public interface PagoRepository extends JpaRepository<Pago, Long> {

    /** Los pagos de una factura, del más antiguo al más reciente. */
    List<Pago> findByFacturaIdOrderByFechaAscIdAsc(Long facturaId);

    /**
     * Los pagos de todas las facturas de un proveedor, del más antiguo al más reciente.
     * {@code FacturaProveedorId} recorre las relaciones: pago, factura, proveedor, id.
     */
    List<Pago> findByFacturaProveedorIdOrderByFechaAscIdAsc(Long proveedorId);
}
