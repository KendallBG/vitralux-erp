package com.vitralux.repository;

import com.vitralux.domain.Pago;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    List<Pago> findAllByVenta_IdOrderByIdAsc(Long ventaId);

    @org.springframework.data.jpa.repository.Query(
            "select p.venta.id, sum(p.monto) from Pago p group by p.venta.id")
    List<Object[]> resumirPorVenta();
}
