package com.vitralux.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "materiales")
public class Material {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 25)
    private String unidad;

    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal existencia = BigDecimal.ZERO;

    public Material() {
    }

    public void mover(BigDecimal cantidadFirmada) {
        BigDecimal nuevaExistencia = existencia.add(cantidadFirmada);
        if (nuevaExistencia.signum() < 0) {
            throw new IllegalArgumentException("No hay existencias suficientes de " + nombre + ".");
        }
        if (nuevaExistencia.compareTo(new BigDecimal("999999999999.999")) > 0) {
            throw new IllegalArgumentException("La existencia supera el límite permitido.");
        }
        existencia = nuevaExistencia;
    }

    public Long getId() {
        return id;
    }
    public String getNombre() {
        return nombre;
    }
    public void setNombre(String nombre) {
        this.nombre = nombre;
    }
    public String getUnidad() {
        return unidad;
    }
    public void setUnidad(String unidad) {
        this.unidad = unidad;
    }
    public BigDecimal getExistencia() {
        return existencia;
    }
}
