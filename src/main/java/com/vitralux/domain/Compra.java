package com.vitralux.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "compras")
public class Compra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 36)
    private String solicitud;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proveedor_id", nullable = false)
    private Proveedor proveedor;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @OneToMany(mappedBy = "compra", cascade = CascadeType.PERSIST)
    @OrderBy("id ASC")
    private List<DetalleCompra> detalles = new ArrayList<>();

    protected Compra() {
    }

    public Compra(Proveedor proveedor, String solicitud) {
        this.proveedor = proveedor;
        this.solicitud = solicitud;
        this.fecha = LocalDate.now();
    }

    public void agregar(Material material, BigDecimal cantidad, BigDecimal costo) {
        DetalleCompra detalle = new DetalleCompra(this, material, cantidad, costo);
        detalles.add(detalle);
        total = total.add(detalle.getSubtotal());
    }

    public Long getId() {
        return id;
    }
    public Proveedor getProveedor() {
        return proveedor;
    }
    public LocalDate getFecha() {
        return fecha;
    }
    public BigDecimal getTotal() {
        return total;
    }
    public List<DetalleCompra> getDetalles() {
        return detalles;
    }
}
