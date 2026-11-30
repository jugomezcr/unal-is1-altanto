package co.edu.unal.sweng1.altanto.presentacion.formulario;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Datos del formulario de registro de un pago (CU-05-HU-02), tal como llegan del
 * navegador. Las anotaciones son reglas de FORMATO; las de negocio están en
 * {@code PagoService}. Ver {@link FacturaForm}.
 */
public class PagoForm {

    @NotNull(message = "Digite la fecha del pago.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @NotNull(message = "Digite el valor del pago.")
    @Positive(message = "El valor debe ser mayor que cero.")
    @Digits(integer = 10, fraction = 2, message = "Máximo 10 enteros y 2 decimales.")
    private BigDecimal valor;

    // Getters y setters: Spring los usa para llenar el formulario y Thymeleaf para leerlo.

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public void setValor(BigDecimal valor) {
        this.valor = valor;
    }
}
