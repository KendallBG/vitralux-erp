package com.vitralux.repository;

import com.vitralux.domain.Instalacion;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface InstalacionRepository extends JpaRepository<Instalacion, Long> {

    @EntityGraph(attributePaths = {"orden", "orden.venta", "orden.venta.cotizacion",
            "orden.venta.cotizacion.cliente", "instalador"})
    List<Instalacion> findAllByOrderByFechaAscIdAsc();

    @EntityGraph(attributePaths = {"orden", "orden.venta", "orden.venta.cotizacion",
            "orden.venta.cotizacion.cliente", "instalador"})
    List<Instalacion> findByInstalador_CorreoOrderByFechaAscIdAsc(String correo);

    @EntityGraph(attributePaths = {"orden", "orden.venta", "orden.venta.cotizacion",
            "orden.venta.cotizacion.cliente", "orden.venta.cotizacion.detalles", "instalador"})
    Optional<Instalacion> findOneById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Instalacion i where i.id = :id")
    Optional<Instalacion> buscarParaActualizar(@Param("id") Long id);
}
