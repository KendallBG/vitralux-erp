package com.vitralux.repository;

import com.vitralux.domain.OrdenTrabajo;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrdenTrabajoRepository extends JpaRepository<OrdenTrabajo, Long> {

    @EntityGraph(attributePaths = {
        "venta", "venta.cotizacion", "venta.cotizacion.cliente"
    })
    List<OrdenTrabajo> findAllByOrderByIdDesc();

    long countByEstadoNot(OrdenTrabajo.Estado estado);

    @EntityGraph(attributePaths = {"venta", "venta.cotizacion", "venta.cotizacion.cliente"})
    List<OrdenTrabajo> findTop5ByEstadoNotOrderByIdDesc(OrdenTrabajo.Estado estado);

    @EntityGraph(attributePaths = {"venta", "venta.cotizacion", "venta.cotizacion.cliente"})
    List<OrdenTrabajo> findByEstadoNotOrderByIdDesc(OrdenTrabajo.Estado estado);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select o from OrdenTrabajo o where o.id = :id")
    java.util.Optional<OrdenTrabajo> buscarParaActualizar(
            @org.springframework.data.repository.query.Param("id") Long id);
}
