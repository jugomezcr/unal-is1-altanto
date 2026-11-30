package co.edu.unal.sweng1.altanto.presentacion.formulario;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Datos del formulario de registro de una factura (CU-05-HU-01), tal como llegan del
 * navegador. Spring llena cada campo con el {@code <input name="...">} del mismo nombre.
 * Las anotaciones son reglas de FORMATO; las de negocio están en {@code FacturaService}.
 * Los límites de {@code @Size} y {@code @Digits} caben en las columnas de {@code facturas}.
 */
public class FacturaForm {

    @NotNull(message = "Elija el proveedor.")
    private Long proveedorId;

    @NotBlank(message = "Digite el número de la factura.")
    @Size(max = 40, message = "El número admite máximo 40 caracteres.")
    private String numero;

    /** {@code iso = DATE}: la fecha viaja como {@code 2026-11-29}, igual que en el navegador. */
    @NotNull(message = "Digite la fecha de la factura.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @NotNull(message = "Digite el valor de la factura.")
    @Positive(message = "El valor debe ser mayor que cero.")
    @Digits(integer = 10, fraction = 2, message = "Máximo 10 enteros y 2 decimales.")
    private BigDecimal valor;

    /** Pago inicial: opcional. Se llenan los dos campos o ninguno. */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaPago;

    @Positive(message = "El valor debe ser mayor que cero.")
    @Digits(integer = 10, fraction = 2, message = "Máximo 10 enteros y 2 decimales.")
    private BigDecimal valorPago;

    /**
     * Regla que mira dos campos a la vez. {@code @AssertTrue}: el método debe dar
     * {@code true}; si no, el error queda con el nombre {@code pagoInicialCompleto}.
     */
    @AssertTrue(message = "Para registrar un pago inicial digite la fecha y el valor, "
            + "o deje ambos vacíos.")
    public boolean isPagoInicialCompleto() {
        return (fechaPago == null) == (valorPago == null);
    }

    // Getters y setters: Spring los usa para llenar el formulario y Thymeleaf para leerlo.

    public Long getProveedorId() {
        return proveedorId;
    }

    public void setProveedorId(Long proveedorId) {
        this.proveedorId = proveedorId;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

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

    public LocalDate getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDate fechaPago) {
        this.fechaPago = fechaPago;
    }

    public BigDecimal getValorPago() {
        return valorPago;
    }

    public void setValorPago(BigDecimal valorPago) {
        this.valorPago = valorPago;
    }
}
