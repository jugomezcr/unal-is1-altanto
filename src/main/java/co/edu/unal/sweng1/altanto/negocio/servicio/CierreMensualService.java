package co.edu.unal.sweng1.altanto.negocio.servicio;

import co.edu.unal.sweng1.altanto.negocio.calculo.CalculadoraDiasFaltantes;
import co.edu.unal.sweng1.altanto.negocio.dto.ResumenCierre;
import co.edu.unal.sweng1.altanto.negocio.excepcion.CierreDuplicadoException;
import co.edu.unal.sweng1.altanto.persistencia.entidad.CierreMensual;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.CierreMensualRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.ConciliacionRepository;
import co.edu.unal.sweng1.altanto.persistencia.repositorio.PagoRepository;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cierre del mes: ventas menos pagos (CU-06-HU-01 y CU-06-HU-02).
 *
 * <p>Flujo: {@link #calcular} no guarda nada y devuelve el resumen con los días sin
 * conciliar; si el Administrador confirma, {@link #confirmar} guarda el cierre. Cancelar
 * es simplemente no llamar a {@code confirmar}.</p>
 */
@Service
public class CierreMensualService {

    private final CierreMensualRepository cierreRepository;
    private final ConciliacionRepository conciliacionRepository;
    private final PagoRepository pagoRepository;
    private final CalculadoraDiasFaltantes calculadoraDiasFaltantes = new CalculadoraDiasFaltantes();

    /** Spring pasa los repositorios al crear el servicio (inyección por constructor). */
    public CierreMensualService(CierreMensualRepository cierreRepository,
                                ConciliacionRepository conciliacionRepository,
                                PagoRepository pagoRepository) {
        this.cierreRepository = cierreRepository;
        this.conciliacionRepository = conciliacionRepository;
        this.pagoRepository = pagoRepository;
    }

    /** Suma ventas y pagos del mes y lista los días sin conciliar. No guarda nada. */
    @Transactional(readOnly = true)
    public ResumenCierre calcular(YearMonth mes) {
        LocalDate desde = mes.atDay(1);
        LocalDate hasta = mes.atEndOfMonth();
        List<LocalDate> conciliadas = conciliacionRepository.listarFechasEntre(desde, hasta);
        return new ResumenCierre(
                mes,
                conciliacionRepository.sumarVentasEntre(desde, hasta),
                pagoRepository.sumarPagosEntre(desde, hasta),
                calculadoraDiasFaltantes.calcular(mes, conciliadas));
    }

    /**
     * Recalcula el mes y guarda el cierre.
     * {@code @Transactional}: si algo falla, no queda nada guardado.
     *
     * @throws CierreDuplicadoException si el mes ya fue cerrado
     */
    @Transactional
    public CierreMensual confirmar(YearMonth mes) {
        if (cierreRepository.existsByAnioAndMes(mes.getYear(), mes.getMonthValue())) {
            throw new CierreDuplicadoException(mes);
        }
        ResumenCierre resumen = calcular(mes);
        return cierreRepository.save(new CierreMensual(mes.getYear(), mes.getMonthValue(),
                resumen.totalVentas(), resumen.totalPagos(), resumen.resultado()));
    }

    /** Los cierres guardados, del más reciente al más antiguo. */
    @Transactional(readOnly = true)
    public List<CierreMensual> historial() {
        return cierreRepository.findAllByOrderByAnioDescMesDesc();
    }
}
