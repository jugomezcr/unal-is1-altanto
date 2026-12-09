package co.edu.unal.sweng1.altanto.presentacion;

import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Formatea meses y prepara sus opciones para las vistas. */
public final class FormatoMes {

    private static final Locale ESPANOL = Locale.forLanguageTag("es");

    private FormatoMes() {
    }

    /** Formatea un año y un mes como {@code 2026-noviembre}. */
    public static String formatear(YearMonth mes) {
        return formatear(mes.getYear(), mes.getMonthValue());
    }

    /** Formatea el año y el número de mes como {@code 2026-noviembre}. */
    public static String formatear(int anio, int mes) {
        return anio + "-" + nombreMes(mes);
    }

    /** Devuelve los doce meses en orden, con su número y nombre en español. */
    public static List<OpcionMes> meses() {
        return Arrays.stream(Month.values())
                .map(mes -> new OpcionMes(mes.getValue(), nombreMes(mes.getValue())))
                .toList();
    }

    private static String nombreMes(int mes) {
        return Month.of(mes).getDisplayName(TextStyle.FULL, ESPANOL).toLowerCase(ESPANOL);
    }

    /** Opción de mes para un selector de formulario. */
    public record OpcionMes(int numero, String nombre) {
    }
}
