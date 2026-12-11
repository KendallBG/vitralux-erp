package com.vitralux.service;

import com.vitralux.domain.Compra;
import com.vitralux.domain.Cotizacion;
import com.vitralux.domain.Instalacion;
import com.vitralux.domain.OrdenTrabajo;
import com.vitralux.domain.Rol;
import com.vitralux.repository.ClienteRepository;
import com.vitralux.repository.CompraRepository;
import com.vitralux.repository.CotizacionRepository;
import com.vitralux.repository.MaterialRepository;
import com.vitralux.repository.OrdenTrabajoRepository;
import com.vitralux.repository.ProveedorRepository;
import com.vitralux.repository.VentaRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PanelService {

    public record Indicador(String clave, long valor) {
    }

    public record Resumen(List<Indicador> indicadores, List<Cotizacion> cotizaciones,
                          List<Compra> compras, List<OrdenTrabajo> ordenes,
                          List<Instalacion> instalaciones) {
    }

    private final ClienteRepository clientes;
    private final CotizacionRepository cotizaciones;
    private final VentaRepository ventas;
    private final CompraRepository compras;
    private final MaterialRepository materiales;
    private final ProveedorRepository proveedores;
    private final OrdenTrabajoRepository ordenes;
    private final InstalacionService instalaciones;

    public PanelService(ClienteRepository clientes, CotizacionRepository cotizaciones,
                        VentaRepository ventas, CompraRepository compras,
                        MaterialRepository materiales, ProveedorRepository proveedores,
                        OrdenTrabajoRepository ordenes, InstalacionService instalaciones) {
        this.clientes = clientes;
        this.cotizaciones = cotizaciones;
        this.ventas = ventas;
        this.compras = compras;
        this.materiales = materiales;
        this.proveedores = proveedores;
        this.ordenes = ordenes;
        this.instalaciones = instalaciones;
    }

    @Transactional(readOnly = true)
    public Resumen consultar(Rol rol, String correo) {
        boolean administrador = rol == Rol.ADMINISTRADOR;
        List<Indicador> indicadores = new ArrayList<>();
        List<Cotizacion> recientes = List.of();
        List<Compra> adquisiciones = List.of();
        List<OrdenTrabajo> trabajos = List.of();
        List<Instalacion> agenda = List.of();

        if (administrador || rol == Rol.VENDEDOR) {
            indicadores.add(new Indicador("panel.customers", clientes.count()));
            indicadores.add(new Indicador("panel.quotes.pending",
                    cotizaciones.countByEstado(Cotizacion.Estado.PENDIENTE)));
            recientes = cotizaciones.findTop5ByOrderByIdDesc();
            if (!administrador) {
                indicadores.add(new Indicador("panel.sales", ventas.count()));
            }
        }
        if (rol == Rol.COMPRAS) {
            indicadores.add(new Indicador("panel.suppliers", proveedores.count()));
            indicadores.add(new Indicador("panel.materials", materiales.count()));
            indicadores.add(new Indicador("panel.purchases", compras.count()));
            indicadores.add(new Indicador("panel.stock.empty",
                    materiales.countByExistenciaLessThanEqual(BigDecimal.ZERO)));
            adquisiciones = compras.findTop5ByOrderByIdDesc();
        }
        if (administrador || rol == Rol.PRODUCCION) {
            indicadores.add(new Indicador("panel.orders.active",
                    ordenes.countByEstadoNot(OrdenTrabajo.Estado.FINALIZADA)));
            trabajos = ordenes.findTop5ByEstadoNotOrderByIdDesc(OrdenTrabajo.Estado.FINALIZADA);
            if (!administrador) {
                indicadores.add(new Indicador("panel.sales", ventas.count()));
            }
        }
        if (administrador || rol == Rol.INSTALADOR) {
            List<Instalacion> asignaciones = instalaciones.listar(correo, administrador);
            long activas = asignaciones.stream()
                    .filter(instalacion -> instalacion.getEstado() != Instalacion.Estado.FINALIZADA).count();
            indicadores.add(new Indicador("panel.installations.active", activas));
            if (!administrador) {
                indicadores.add(new Indicador("panel.installations.done", asignaciones.size() - activas));
            }
            agenda = asignaciones.stream()
                    .filter(instalacion -> instalacion.getEstado() != Instalacion.Estado.FINALIZADA)
                    .limit(5).toList();
        }
        return new Resumen(indicadores, recientes, adquisiciones, trabajos, agenda);
    }
}
