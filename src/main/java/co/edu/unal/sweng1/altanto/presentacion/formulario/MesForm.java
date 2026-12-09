package co.edu.unal.sweng1.altanto.presentacion.formulario;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.YearMonth;

/** Mes seleccionado para calcular o confirmar un cierre. */
public class MesForm {

    /** Año del cierre, entre 1900 y 2100. */
    @NotNull(message = "Digite el año.")
    @Min(value = 1900, message = "El año debe ser 1900 o posterior.")
    @Max(value = 2100, message = "El año debe ser 2100 o anterior.")
    private Integer anio;

    /** Mes del cierre, entre 1 y 12. */
    @NotNull(message = "Elija el mes.")
    @Min(value = 1, message = "El mes debe estar entre 1 y 12.")
    @Max(value = 12, message = "El mes debe estar entre 1 y 12.")
    private Integer mes;

    /** Convierte los campos del formulario a un mes-año. */
    public YearMonth convertirAMes() {
        return YearMonth.of(anio, mes);
    }

    /** Crea un formulario con el año y el mes indicados. */
    public static MesForm desde(YearMonth mes) {
        MesForm form = new MesForm();
        form.setAnio(mes.getYear());
        form.setMes(mes.getMonthValue());
        return form;
    }

    public Integer getAnio() {
        return anio;
    }

    public void setAnio(Integer anio) {
        this.anio = anio;
    }

    public Integer getMes() {
        return mes;
    }

    public void setMes(Integer mes) {
        this.mes = mes;
    }
}
