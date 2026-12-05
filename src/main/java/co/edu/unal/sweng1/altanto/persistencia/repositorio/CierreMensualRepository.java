package co.edu.unal.sweng1.altanto.persistencia.repositorio;

import co.edu.unal.sweng1.altanto.persistencia.entidad.CierreMensual;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la tabla {@code cierres_mensuales} (CU-06-HU-02).
 * Ver {@link ConciliacionRepository} para entender las consultas derivadas.
 */
public interface CierreMensualRepository extends JpaRepository<CierreMensual, Long> {

    /** {@code true} si ya existe un cierre guardado para ese año y mes. */
    boolean existsByAnioAndMes(int anio, int mes);

    /** El cierre de un año y mes específicos, si existe. */
    Optional<CierreMensual> findByAnioAndMes(int anio, int mes);

    /** Todos los cierres registrados, del más reciente al más antiguo. */
    List<CierreMensual> findAllByOrderByAnioDescMesDesc();
}
