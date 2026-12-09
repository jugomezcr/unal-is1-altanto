package co.edu.unal.sweng1.altanto.negocio.calculo;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Encuentra los días de un mes que no tienen conciliación (CU-06-HU-01).
 * Cálculo puro: sin Spring ni base de datos, así se prueba con un simple {@code new}.
 */
public class CalculadoraDiasFaltantes {

    /**
     * Los días del mes (de menor a mayor) que no están en {@code fechasConciliadas}.
     * {@code YearMonth} es "año + mes" (como {@code (2026, 11)} en Python).
     */
    public List<LocalDate> calcular(YearMonth mes, Collection<LocalDate> fechasConciliadas) {
        List<LocalDate> faltantes = new ArrayList<>();
        for (int dia = 1; dia <= mes.lengthOfMonth(); dia++) {
            LocalDate fecha = mes.atDay(dia);
            if (!fechasConciliadas.contains(fecha)) {
                faltantes.add(fecha);
            }
        }
        return faltantes;
    }
}
