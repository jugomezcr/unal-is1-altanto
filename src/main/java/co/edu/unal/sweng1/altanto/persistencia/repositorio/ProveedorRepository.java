package co.edu.unal.sweng1.altanto.persistencia.repositorio;

import co.edu.unal.sweng1.altanto.persistencia.entidad.Proveedor;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

/**
 * Acceso a la tabla {@code proveedores}.
 * Ver {@link ConciliacionRepository} para entender las consultas derivadas.
 */
public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {

    /** El catálogo: los proveedores activos, en orden alfabético de razón social. */
    List<Proveedor> findByActivoTrueOrderByRazonSocialAsc();

    /**
     * El proveedor con ese id, dejando su fila bloqueada hasta que termine la transacción:
     * quien pida el mismo bloqueo, espera. Las lecturas normales no esperan.
     * {@code @Lock(PESSIMISTIC_WRITE)} hace que la consulta termine en {@code FOR UPDATE};
     * solo se puede llamar dentro de un {@code @Transactional}. En el nombre,
     * {@code WithLock} es descriptivo: Spring busca por {@code id}.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Proveedor> findWithLockById(Long id);
}
