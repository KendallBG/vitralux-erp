package com.vitralux.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "detalle_compras")
public class DetalleCompra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "compra_id", nullable = false)
    private Compra compra;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "material_id", nullable = false)
    private Material material;

    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal cantidad;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal costo;

    protected DetalleCompra() {
    }

    public DetalleCompra(Compra compra, Material material, BigDecimal cantidad, BigDecimal costo) {
        this.compra = compra;
        this.material = material;
        this.cantidad = cantidad;
        this.costo = costo;
    }

    public Material getMaterial() {
        return material;
    }
    public BigDecimal getCantidad() {
        return cantidad;
    }
    public BigDecimal getCosto() {
        return costo;
    }

    public BigDecimal getSubtotal() {
        return cantidad.multiply(costo).setScale(2, RoundingMode.HALF_UP);
    }
}
