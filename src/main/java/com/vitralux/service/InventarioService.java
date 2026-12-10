package com.vitralux.service;

import com.vitralux.domain.Material;
import com.vitralux.domain.MovimientoInventario;
import com.vitralux.repository.MaterialRepository;
import com.vitralux.repository.MovimientoInventarioRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventarioService {

    private final MaterialRepository materialRepository;
    private final MovimientoInventarioRepository movimientoRepository;

    public InventarioService(MaterialRepository materialRepository,
                             MovimientoInventarioRepository movimientoRepository) {
        this.materialRepository = materialRepository;
        this.movimientoRepository = movimientoRepository;
    }

    public List<Material> listar() {
        return materialRepository.findAllByOrderByNombreAsc();
    }

    public List<MovimientoInventario> listarMovimientos() {
        return movimientoRepository.findAllByOrderByIdDesc();
    }

    @Transactional
    public void registrarMaterial(String nombre, String unidad, BigDecimal inicial, String responsable) {
        if (nombre == null || nombre.isBlank() || nombre.length() > 120
                || unidad == null || unidad.isBlank() || unidad.length() > 25) {
            throw new IllegalArgumentException("Completá el nombre y la unidad del material.");
        }
        if (inicial == null || inicial.signum() < 0) {
            throw new IllegalArgumentException("La existencia inicial debe ser cero o mayor.");
        }
        Material material = new Material();
        material.setNombre(nombre.strip());
        material.setUnidad(unidad.strip());
        materialRepository.save(material);
        if (inicial.signum() > 0) {
            validarCantidad(inicial);
            material.mover(inicial);
            movimientoRepository.save(new MovimientoInventario(material,
                    MovimientoInventario.Tipo.ENTRADA, inicial, "Existencia inicial", responsable));
        }
    }

    @Transactional
    public void mover(Long materialId, MovimientoInventario.Tipo tipo, BigDecimal cantidad,
                      String motivo, String responsable) {
        validarCantidad(cantidad);
        if (tipo == null || motivo == null || motivo.isBlank() || motivo.length() > 255) {
            throw new IllegalArgumentException("Seleccioná el tipo y describí el motivo del movimiento.");
        }
        Material material = materialRepository.buscarParaActualizar(materialId)
                .orElseThrow(() -> new IllegalArgumentException("Material no encontrado."));
        material.mover(tipo == MovimientoInventario.Tipo.ENTRADA ? cantidad : cantidad.negate());
        movimientoRepository.save(new MovimientoInventario(
                material, tipo, cantidad, motivo.strip(), responsable));
    }

    public void validarCantidad(BigDecimal cantidad) {
        if (cantidad == null || cantidad.signum() <= 0 || cantidad.scale() > 3
                || cantidad.compareTo(new BigDecimal("999999999999.999")) > 0) {
            throw new IllegalArgumentException("Usá una cantidad positiva con hasta tres decimales.");
        }
    }
}
