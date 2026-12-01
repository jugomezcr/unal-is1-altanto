package co.edu.unal.sweng1.altanto.persistencia.repositorio;

import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

/**
 * Acceso a la tabla {@code facturas} (CU-05-HU-01).
 * Ver {@link ConciliacionRepository} para entender las consultas derivadas.
 */
public interface FacturaRepository extends JpaRepository<Factura, Long> {

    /** ¿Ese proveedor ya tiene una factura con ese número? */
    boolean existsByProveedorIdAndNumero(Long proveedorId, String numero);

    /** Las facturas de un proveedor, de la más reciente a la más antigua. */
    List<Factura> findByProveedorIdOrderByFechaDescIdDesc(Long proveedorId);

    /**
     * La factura con ese id, dejando su fila bloqueada hasta que termine la transacción:
     * quien pida el mismo bloqueo, espera. Lo usa el registro de pagos (CU-05-HU-02).
     * Ver {@link ProveedorRepository#findWithLockById}.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Factura> findWithLockById(Long id);
}
