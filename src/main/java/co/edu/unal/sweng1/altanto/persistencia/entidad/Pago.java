package co.edu.unal.sweng1.altanto.persistencia.entidad;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Un pago sobre una factura de un proveedor (tabla {@code pagos}, CU-05-HU-02).
 * Es un "registro": se crea una vez y no se modifica (por eso no tiene setters).
 * El saldo de la factura no se guarda: se calcula a partir de sus pagos.
 */
@Entity
@Table(name = "pagos")
public class Pago {

    /** Llave primaria; la asigna la secuencia {@code pago_seq}. */
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "pago_seq")
    @SequenceGenerator(name = "pago_seq", sequenceName = "pago_seq", allocationSize = 1)
    private Long id;

    /** Factura que se paga. {@code @ManyToOne}: una factura puede tener muchos pagos. */
    @ManyToOne
    @JoinColumn(name = "factura_id", nullable = false)
    private Factura factura;

    /** Fecha en que se hizo el pago. */
    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    /** Valor pagado, en pesos. */
    @Column(name = "valor", nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    /** Constructor vacío que exige JPA. */
    protected Pago() {
    }

    /** Constructor con todos los datos de un pago nuevo. */
    public Pago(Factura factura, LocalDate fecha, BigDecimal valor) {
        this.factura = factura;
        this.fecha = fecha;
        this.valor = valor;
    }

    // Solo getters (Thymeleaf y los servicios los usan para leer).

    public Long getId() {
        return id;
    }

    public Factura getFactura() {
        return factura;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public BigDecimal getValor() {
        return valor;
    }
}
