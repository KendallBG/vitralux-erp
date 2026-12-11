package com.vitralux.service;

import com.vitralux.domain.Venta;
import com.vitralux.repository.PagoRepository;
import com.vitralux.repository.VentaRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReporteService {

    public record Fila(Long id, String cliente, LocalDate fecha, BigDecimal total,
                       BigDecimal abonado, BigDecimal saldo) {
    }

    public record Resumen(List<Fila> filas, BigDecimal total, BigDecimal abonado, BigDecimal saldo) {
    }

    private final VentaRepository ventaRepository;
    private final PagoRepository pagoRepository;

    public ReporteService(VentaRepository ventaRepository, PagoRepository pagoRepository) {
        this.ventaRepository = ventaRepository;
        this.pagoRepository = pagoRepository;
    }

    @Transactional(readOnly = true, isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Resumen consultar(LocalDate desde, LocalDate hasta, boolean pendientes) {
        if (desde == null || hasta == null || desde.isAfter(hasta)) {
            throw new IllegalArgumentException("Revisá las fechas del período consultado.");
        }
        Map<Long, BigDecimal> abonos = new HashMap<>();
        for (Object[] resultado : pagoRepository.resumirPorVenta()) {
            abonos.put((Long) resultado[0], (BigDecimal) resultado[1]);
        }
        List<Fila> filas = ventaRepository.findAllByOrderByIdDesc().stream()
                .filter(venta -> !venta.getFecha().isBefore(desde) && !venta.getFecha().isAfter(hasta))
                .map(venta -> fila(venta, abonos.getOrDefault(venta.getId(), BigDecimal.ZERO)))
                .filter(fila -> !pendientes || fila.saldo().signum() > 0).toList();
        return new Resumen(filas,
                filas.stream().map(Fila::total).reduce(BigDecimal.ZERO, BigDecimal::add),
                filas.stream().map(Fila::abonado).reduce(BigDecimal.ZERO, BigDecimal::add),
                filas.stream().map(Fila::saldo).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private Fila fila(Venta venta, BigDecimal abonado) {
        return new Fila(venta.getId(), venta.getCliente().getNombre(), venta.getFecha(),
                venta.getTotal(), abonado, venta.getTotal().subtract(abonado));
    }
}
