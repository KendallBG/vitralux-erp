package com.vitralux.repository;

import com.vitralux.domain.SeguimientoInstalacion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeguimientoInstalacionRepository extends JpaRepository<SeguimientoInstalacion, Long> {

    List<SeguimientoInstalacion> findByInstalacion_IdOrderByRegistradoEnDescIdDesc(Long instalacionId);
}
