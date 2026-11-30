package co.edu.unal.sweng1.altanto.persistencia.repositorio;

import co.edu.unal.sweng1.altanto.persistencia.entidad.Factura;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la tabla {@code facturas} (CU-05-HU-01).
 * Ver {@link ConciliacionRepository} para entender las consultas derivadas.
 */
public interface FacturaRepository extends JpaRepository<Factura, Long> {

    /** ¿Ese proveedor ya tiene una factura con ese número? */
    boolean existsByProveedorIdAndNumero(Long proveedorId, String numero);
}
