package com.vitralux.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "instalaciones")
public class Instalacion {

    public enum Estado {
        PROGRAMADA, EN_PROCESO, PENDIENTE, FINALIZADA, GARANTIA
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

    @Column(length = 4000)
    private String observaciones;

    @Column(length = 2000)
    private String pendientes;

    @Column(length = 2000)
    private String incidencias;

    @Column(length = 2000)
    private String garantia;

    protected Instalacion() {
    }

    public Instalacion(OrdenTrabajo orden, Usuario instalador, LocalDate fecha) {
        this.orden = orden;
        this.instalador = instalador;
        this.fecha = fecha;
        this.estado = Estado.PROGRAMADA;
    }

    public void actualizar(Estado nuevoEstado) {
        actualizar(nuevoEstado, observaciones, pendientes, incidencias, garantia);
    }

    public void actualizar(Estado nuevoEstado, String observaciones, String pendientes,
                           String incidencias, String garantia) {
        if (nuevoEstado == null) {
            throw new IllegalArgumentException("Seleccioná un estado válido.");
        }
        String notas = validarTexto(observaciones, 4000);
        String tareas = validarTexto(pendientes, 2000);
        String sucesos = validarTexto(incidencias, 2000);
        String cobertura = validarTexto(garantia, 2000);
        if (nuevoEstado == Estado.PENDIENTE && tareas.isBlank()) {
            throw new IllegalArgumentException("installation.error.pending");
        }
        if (nuevoEstado == Estado.GARANTIA && cobertura.isBlank()) {
            throw new IllegalArgumentException("installation.error.warranty");
        }
        if (nuevoEstado == Estado.FINALIZADA && !tareas.isBlank()) {
            throw new IllegalArgumentException("installation.error.finish");
        }
        this.estado = nuevoEstado;
        this.observaciones = notas;
        this.pendientes = tareas;
        this.incidencias = sucesos;
        this.garantia = cobertura;
    }

    private String validarTexto(String valor, int limite) {
        String texto = valor == null ? "" : valor.strip();
        if (texto.length() > limite) {
            throw new IllegalArgumentException("installation.error.length");
        }
        return texto;
    }

    public Long getId() { return id; }
    public OrdenTrabajo getOrden() { return orden; }
    public Usuario getInstalador() { return instalador; }
    public LocalDate getFecha() { return fecha; }
    public Estado getEstado() { return estado; }
    public String getObservaciones() { return observaciones; }
    public String getPendientes() { return pendientes; }
    public String getIncidencias() { return incidencias; }
    public String getGarantia() { return garantia; }
}
