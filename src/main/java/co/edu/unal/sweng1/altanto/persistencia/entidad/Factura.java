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
 * Una factura de un proveedor (tabla {@code facturas}, CU-05-HU-01).
 * Es un "registro": se crea una vez y no se modifica (por eso no tiene setters).
 */
@Entity
@Table(name = "facturas")
public class Factura {

    /** Llave primaria; la asigna la secuencia {@code factura_seq}. */
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "factura_seq")
    @SequenceGenerator(name = "factura_seq", sequenceName = "factura_seq", allocationSize = 1)
    private Long id;

    /** Quién expidió la factura. {@code @ManyToOne}: un proveedor puede tener muchas facturas. */
    @ManyToOne
    @JoinColumn(name = "proveedor_id", nullable = false)
    private Proveedor proveedor;

    /** Número que trae impreso la factura. Es texto: puede llevar letras y guiones. */
    @Column(name = "numero", nullable = false, length = 40)
    private String numero;

    /** Fecha de la factura. */
    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    /** Valor total, en pesos. {@code BigDecimal} guarda los decimales sin errores de redondeo. */
    @Column(name = "valor", nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    /** Constructor vacío que exige JPA. */
    protected Factura() {
    }

    /** Constructor con todos los datos de una factura nueva. */
    public Factura(Proveedor proveedor, String numero, LocalDate fecha, BigDecimal valor) {
        this.proveedor = proveedor;
        this.numero = numero;
        this.fecha = fecha;
        this.valor = valor;
    }

    // Solo getters (Thymeleaf y los servicios los usan para leer).

    public Long getId() {
        return id;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public String getNumero() {
        return numero;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public BigDecimal getValor() {
        return valor;
    }
}
