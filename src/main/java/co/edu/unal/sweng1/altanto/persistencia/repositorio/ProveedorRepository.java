package co.edu.unal.sweng1.altanto.persistencia.repositorio;

import co.edu.unal.sweng1.altanto.persistencia.entidad.Proveedor;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la tabla {@code proveedores}.
 * Ver {@link ConciliacionRepository} para entender las consultas derivadas.
 */
public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {

    /** El catálogo: los proveedores activos, en orden alfabético de razón social. */
    List<Proveedor> findByActivoTrueOrderByRazonSocialAsc();
}
