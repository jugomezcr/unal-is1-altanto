package co.edu.unal.sweng1.altanto.persistencia.repositorio;

import co.edu.unal.sweng1.altanto.persistencia.entidad.ConciliacionDiaria;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Acceso a la tabla {@code conciliaciones_diarias}.
 *
 * <p><b>¿Por qué es una interfaz sin código?</b> Spring Data JPA escribe la implementación
 * al arrancar. Al extender {@code JpaRepository<ConciliacionDiaria, Long>} (entidad, tipo de
 * la llave) se heredan {@code save}, {@code findById}, {@code findAll}, {@code delete}...</p>
 *
 * <p>Para los métodos de abajo, Spring "lee" el NOMBRE y arma el SQL (consultas derivadas):
 * {@code findByFechaConciliacion} → {@code SELECT ... WHERE fecha_conciliacion = ?}.</p>
 */
public interface ConciliacionRepository extends JpaRepository<ConciliacionDiaria, Long> {

    /**
     * La conciliación de una fecha, si existe.
     * {@code Optional} es una "caja" que puede venir vacía (en vez de devolver {@code null}).
     */
    Optional<ConciliacionDiaria> findByFechaConciliacion(LocalDate fecha);

    /** Todas, de la fecha más reciente a la más antigua ({@code ORDER BY ... DESC}). */
    List<ConciliacionDiaria> findAllByOrderByFechaConciliacionDesc();

    /**
     * Suma de las ventas del reporte Z de las conciliaciones CONFIRMADAS entre dos fechas
     * (ambas incluidas); 0 si no hay. Un borrador aún no es una venta firme, no suma.
     * {@code @Query} escribe la consulta a mano en JPQL: es como SQL, pero sobre la
     * ENTIDAD y sus atributos (no sobre la tabla y sus columnas). {@code COALESCE} cambia
     * el {@code NULL} que da {@code SUM} sin filas por 0. {@code @Param} enlaza cada
     * {@code :nombre} de la consulta con el argumento del método.
     */
    @Query("SELECT COALESCE(SUM(c.totalVentaReporteZ), 0) FROM ConciliacionDiaria c "
            + "WHERE c.estado = co.edu.unal.sweng1.altanto.persistencia.entidad.EstadoConciliacion.CONFIRMADA AND c.fechaConciliacion BETWEEN :desde AND :hasta")
    BigDecimal sumarVentasEntre(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    /** Las fechas con conciliación CONFIRMADA entre dos fechas (ambas incluidas). */
    @Query("SELECT c.fechaConciliacion FROM ConciliacionDiaria c "
            + "WHERE c.estado = co.edu.unal.sweng1.altanto.persistencia.entidad.EstadoConciliacion.CONFIRMADA AND c.fechaConciliacion BETWEEN :desde AND :hasta")
    List<LocalDate> listarFechasEntre(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);
}
