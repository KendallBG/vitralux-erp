package com.vitralux.service;

import com.vitralux.domain.Compra;
import com.vitralux.domain.Material;
import com.vitralux.domain.MovimientoInventario;
import com.vitralux.domain.Proveedor;
import com.vitralux.repository.CompraRepository;
import com.vitralux.repository.MaterialRepository;
import com.vitralux.repository.ProveedorRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompraService {

    private final CompraRepository compraRepository;
    private final MaterialRepository materialRepository;
    private final ProveedorRepository proveedorRepository;
    private final InventarioService inventarioService;

    public CompraService(CompraRepository compraRepository,
                         MaterialRepository materialRepository,
                         ProveedorRepository proveedorRepository,
                         InventarioService inventarioService) {
        this.compraRepository = compraRepository;
        this.materialRepository = materialRepository;
        this.proveedorRepository = proveedorRepository;
        this.inventarioService = inventarioService;
    }

    public List<Compra> listar() {
        return compraRepository.findAllByOrderByIdDesc();
    }

    public Optional<Compra> buscar(Long id) {
        return compraRepository.findOneById(id);
    }

    public Optional<Compra> buscarSolicitud(String solicitud) {
        return compraRepository.findBySolicitud(solicitud);
    }

    @Transactional
    public Compra registrar(Long proveedorId, List<Long> materiales,
                            List<BigDecimal> cantidades, List<BigDecimal> costos,
                            String solicitud, String responsable) {
        if (solicitud == null || !solicitud.matches("[0-9a-fA-F-]{36}")) {
            throw new IllegalArgumentException("Volvé a abrir el formulario de compra.");
        }
        Optional<Compra> existente = buscarSolicitud(solicitud);
        if (existente.isPresent()) {
            return existente.get();
        }
        if (materiales == null || cantidades == null || costos == null || materiales.isEmpty()
                || materiales.size() > 50 || materiales.size() != cantidades.size()
                || materiales.size() != costos.size()) {
            throw new IllegalArgumentException("Agregá entre 1 y 50 líneas completas.");
        }
        if (materiales.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("Seleccioná un material válido en cada línea.");
        }

        Proveedor proveedor = proveedorRepository.findById(proveedorId)
                .orElseThrow(() -> new IllegalArgumentException("Proveedor no encontrado."));
        Compra compra = new Compra(proveedor, solicitud);

        // Un orden común de bloqueo evita conflictos entre compras simultáneas.
        materiales.stream().distinct().sorted().forEach(id ->
                materialRepository.buscarParaActualizar(id)
                        .orElseThrow(() -> new IllegalArgumentException("Material no encontrado.")));

        for (int i = 0; i < materiales.size(); i++) {
            BigDecimal cantidad = cantidades.get(i);
            BigDecimal costo = costos.get(i);
            inventarioService.validarCantidad(cantidad);
            if (costo == null || costo.signum() < 0 || costo.scale() > 2
                    || costo.compareTo(new BigDecimal("9999999999.99")) > 0) {
                throw new IllegalArgumentException("Ingresá un costo válido con hasta dos decimales.");
            }
            Material material = materialRepository.findById(materiales.get(i))
                    .orElseThrow(() -> new IllegalArgumentException("Material no encontrado."));
            compra.agregar(material, cantidad, costo);
        }
        if (compra.getTotal().compareTo(new BigDecimal("99999999999999999.99")) > 0) {
            throw new IllegalArgumentException("El total supera el límite permitido.");
        }

        // La clave única impide duplicar una compra al reenviar el formulario.
        compraRepository.saveAndFlush(compra);
        for (int i = 0; i < materiales.size(); i++) {
            inventarioService.mover(materiales.get(i), MovimientoInventario.Tipo.ENTRADA,
                    cantidades.get(i), "Compra C-" + compra.getId(), responsable);
        }
        return compra;
    }
}
