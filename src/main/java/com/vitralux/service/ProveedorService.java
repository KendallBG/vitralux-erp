package com.vitralux.service;

import com.vitralux.domain.Proveedor;
import com.vitralux.repository.ProveedorRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProveedorService {

    private final ProveedorRepository proveedorRepository;

    public ProveedorService(ProveedorRepository proveedorRepository) {
        this.proveedorRepository = proveedorRepository;
    }

    public List<Proveedor> listar() {
        return proveedorRepository.findAllByOrderByNombreAsc();
    }

    public Proveedor buscar(Long id) {
        return proveedorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Proveedor no encontrado."));
    }

    @Transactional
    public void guardar(Long id, Proveedor datos) {
        validarTexto(datos.getNombre(), 120, "nombre");
        validarTexto(datos.getTelefono(), 25, "teléfono");
        validarTexto(datos.getCorreo(), 150, "correo");
        if (!datos.getCorreo().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new IllegalArgumentException("Ingresá un correo válido.");
        }
        Proveedor proveedor = id == null ? new Proveedor() : buscar(id);
        proveedor.setNombre(datos.getNombre().strip());
        proveedor.setTelefono(datos.getTelefono().strip());
        proveedor.setCorreo(datos.getCorreo().strip());
        proveedorRepository.save(proveedor);
    }

    private void validarTexto(String valor, int limite, String campo) {
        if (valor == null || valor.isBlank() || valor.length() > limite) {
            throw new IllegalArgumentException("Revisá el " + campo + " del proveedor.");
        }
    }
}
