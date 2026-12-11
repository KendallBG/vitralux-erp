package com.vitralux.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "instalaciones")
public class Instalacion {

    public enum Estado {
        PROGRAMADA, EN_PROCESO, FINALIZADA
    }


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "orden_id", nullable = false)
    private OrdenTrabajo orden;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario instalador;

    @Column(nullable = false)
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Estado estado;

    protected Instalacion() {
    }

    public Instalacion(OrdenTrabajo orden, Usuario instalador, LocalDate fecha) {
        this.orden = orden;
        this.instalador = instalador;
        this.fecha = fecha;
        this.estado = Estado.PROGRAMADA;
    }

    public void actualizar(Estado nuevoEstado) {
        if (nuevoEstado == null) {
            throw new IllegalArgumentException("Seleccioná un estado válido.");
        }
        if (estado == nuevoEstado) {
            return;
        }
        if ((estado == Estado.PROGRAMADA && nuevoEstado == Estado.EN_PROCESO)
                || (estado == Estado.EN_PROCESO && nuevoEstado == Estado.FINALIZADA)) {
            estado = nuevoEstado;
            return;
        }
        throw new IllegalArgumentException("La instalación debe avanzar de Programada a En proceso y después a Finalizada.");
    }

    public Long getId() {
        return id;
    }

    public OrdenTrabajo getOrden() {
        return orden;
    }

    public Usuario getInstalador() {
        return instalador;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public Estado getEstado() {
        return estado;
    }

}
