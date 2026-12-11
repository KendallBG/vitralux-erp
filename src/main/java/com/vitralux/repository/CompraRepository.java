package com.vitralux.repository;

import com.vitralux.domain.Compra;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompraRepository extends JpaRepository<Compra, Long> {

    @EntityGraph(attributePaths = "proveedor")
    List<Compra> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = "proveedor")
    List<Compra> findTop5ByOrderByIdDesc();

    @EntityGraph(attributePaths = {"proveedor", "detalles", "detalles.material"})
    Optional<Compra> findOneById(Long id);

    Optional<Compra> findBySolicitud(String solicitud);
}
