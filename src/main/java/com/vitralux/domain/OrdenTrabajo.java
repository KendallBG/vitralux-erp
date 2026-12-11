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
import java.time.LocalDate;

@Entity
@Table(name = "ordenes_trabajo")
public class OrdenTrabajo {

    public enum Estado {
        PENDIENTE, EN_PROCESO, FINALIZADA
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id", nullable = false)
    private Venta venta;

    @Column(nullable = false)
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Estado estado;

    protected OrdenTrabajo() {
    }

    public OrdenTrabajo(Venta venta) {
        this.venta = venta;
        this.fecha = LocalDate.now();
        this.estado = Estado.PENDIENTE;
    }

    public void actualizarEstado(Estado nuevoEstado) {
        if (nuevoEstado == null) {
            throw new IllegalArgumentException("Seleccioná un estado válido.");
        }
        if (estado == nuevoEstado) {
            return;
        }
        if ((estado == Estado.PENDIENTE && nuevoEstado == Estado.EN_PROCESO)
                || (estado == Estado.EN_PROCESO && nuevoEstado == Estado.FINALIZADA)) {
            estado = nuevoEstado;
            return;
        }
        throw new IllegalArgumentException("La orden debe avanzar de Pendiente a En proceso y después a Finalizada.");
    }

    public Long getId() {
        return id;
    }

    public Venta getVenta() {
        return venta;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public Estado getEstado() {
        return estado;
    }
}
