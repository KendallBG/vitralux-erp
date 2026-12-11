package com.vitralux.repository;

import com.vitralux.domain.Material;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface MaterialRepository extends JpaRepository<Material, Long> {

    List<Material> findAllByOrderByNombreAsc();

    long countByExistenciaLessThanEqual(java.math.BigDecimal existencia);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Material m where m.id = :id")
    Optional<Material> buscarParaActualizar(@org.springframework.data.repository.query.Param("id") Long id);
}
