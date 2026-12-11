package com.vitralux.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "seguimientos_instalacion")
public class SeguimientoInstalacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "instalacion_id", nullable = false)
    private Instalacion instalacion;

    @Column(nullable = false)
    private LocalDateTime registradoEn;

    @Column(nullable = false, length = 150)
    private String responsable;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Instalacion.Estado estado;

    @Column(length = 4000)
    private String observaciones;

    @Column(length = 2000)
    private String pendientes;

    @Column(length = 2000)
    private String incidencias;

    @Column(length = 2000)
    private String garantia;

    protected SeguimientoInstalacion() {
    }

    public SeguimientoInstalacion(Instalacion instalacion, String responsable) {
        this.instalacion = instalacion;
        this.registradoEn = LocalDateTime.now();
        this.responsable = responsable;
        this.estado = instalacion.getEstado();
        this.observaciones = instalacion.getObservaciones();
        this.pendientes = instalacion.getPendientes();
        this.incidencias = instalacion.getIncidencias();
        this.garantia = instalacion.getGarantia();
    }

    public Long getId() { return id; }
    public LocalDateTime getRegistradoEn() { return registradoEn; }
    public String getResponsable() { return responsable; }
    public Instalacion.Estado getEstado() { return estado; }
    public String getObservaciones() { return observaciones; }
    public String getPendientes() { return pendientes; }
    public String getIncidencias() { return incidencias; }
    public String getGarantia() { return garantia; }
}
