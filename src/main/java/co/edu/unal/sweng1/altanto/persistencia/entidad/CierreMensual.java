package co.edu.unal.sweng1.altanto.persistencia.entidad;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Cierre contable de un mes (tabla {@code cierres_mensuales}, CU-06-HU-02).
 * Es un "registro": se confirma una vez por mes y no se modifica (por eso no tiene setters).
 */
@Entity
@Table(
        name = "cierres_mensuales",
        uniqueConstraints = @UniqueConstraint(name = "uq_cierre_anio_mes", columnNames = {"anio", "mes"})
)
public class CierreMensual {

    /** Llave primaria; la asigna la secuencia {@code cierre_seq}. */
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "cierre_seq")
    @SequenceGenerator(name = "cierre_seq", sequenceName = "cierre_seq", allocationSize = 1)
    private Long id;

    /** Año del cierre (por ejemplo, 2026). */
    @Column(name = "anio", nullable = false)
    private int anio;

    /** Mes del cierre, de 1 (enero) a 12 (diciembre). */
    @Column(name = "mes", nullable = false)
    private int mes;

    /** Suma de las ventas diarias (reporte Z) registradas en ese mes, en pesos. */
    @Column(name = "total_ventas", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalVentas;

    /** Suma de los pagos a proveedores realizados en ese mes, en pesos. */
    @Column(name = "total_pagos", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalPagos;

    /** Diferencia {@code totalVentas - totalPagos}; puede ser negativa. */
    @Column(name = "resultado", nullable = false, precision = 14, scale = 2)
    private BigDecimal resultado;

    /** Fecha y hora en que se confirmó y guardó el cierre. */
    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;

    /** Constructor vacío que exige JPA. */
    protected CierreMensual() {
    }

    /** Constructor con fecha y hora de registro explícitas. */
    public CierreMensual(
            int anio,
            int mes,
            BigDecimal totalVentas,
            BigDecimal totalPagos,
            BigDecimal resultado,
            LocalDateTime fechaRegistro) {
        this.anio = anio;
        this.mes = mes;
        this.totalVentas = totalVentas;
        this.totalPagos = totalPagos;
        this.resultado = resultado;
        this.fechaRegistro = fechaRegistro;
    }

    /** Constructor para un cierre nuevo que toma la fecha y hora actuales. */
    public CierreMensual(
            int anio,
            int mes,
            BigDecimal totalVentas,
            BigDecimal totalPagos,
            BigDecimal resultado) {
        this(anio, mes, totalVentas, totalPagos, resultado, LocalDateTime.now());
    }

    public Long getId() {
        return id;
    }

    public int getAnio() {
        return anio;
    }

    public int getMes() {
        return mes;
    }

    public BigDecimal getTotalVentas() {
        return totalVentas;
    }

    public BigDecimal getTotalPagos() {
        return totalPagos;
    }

    public BigDecimal getResultado() {
        return resultado;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }
}
