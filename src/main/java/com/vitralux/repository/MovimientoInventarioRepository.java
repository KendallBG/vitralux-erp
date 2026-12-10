package com.vitralux.repository;

import com.vitralux.domain.MovimientoInventario;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {

    @EntityGraph(attributePaths = "material")
    List<MovimientoInventario> findAllByOrderByIdDesc();
}
