package com.vitralux.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "movimientos_inventario")
public class MovimientoInventario {

    public enum Tipo {
        ENTRADA, SALIDA
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "material_id", nullable = false)
    private Material material;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Tipo tipo;

    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal cantidad;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(nullable = false, length = 255)
    private String motivo;

    @Column(nullable = false, length = 150)
    private String responsable;

    protected MovimientoInventario() {
    }

    public MovimientoInventario(Material material, Tipo tipo, BigDecimal cantidad,
                                String motivo, String responsable) {
        this.material = material;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.motivo = motivo;
        this.responsable = responsable;
        this.fecha = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }
    public Material getMaterial() {
        return material;
    }
    public Tipo getTipo() {
        return tipo;
    }
    public BigDecimal getCantidad() {
        return cantidad;
    }
    public LocalDateTime getFecha() {
        return fecha;
    }
    public String getMotivo() {
        return motivo;
    }
    public String getResponsable() {
        return responsable;
    }
}
