package com.vitralux.service;

import com.vitralux.domain.*;
import com.vitralux.repository.*;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InstalacionService {

    private final InstalacionRepository instalacionRepository;
    private final OrdenTrabajoRepository ordenRepository;
    private final UsuarioRepository usuarioRepository;

    public InstalacionService(InstalacionRepository instalacionRepository,
                              OrdenTrabajoRepository ordenRepository,
                              UsuarioRepository usuarioRepository) {
        this.instalacionRepository = instalacionRepository;
        this.ordenRepository = ordenRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public List<Instalacion> listar(String correo, boolean administrador) {
        return administrador ? instalacionRepository.findAllByOrderByFechaAscIdAsc()
                : instalacionRepository.findByInstalador_CorreoOrderByFechaAscIdAsc(correo);
    }

    public List<Usuario> instaladores() {
        return usuarioRepository.findAllByOrderByNombreAsc().stream()
                .filter(usuario -> usuario.getRol() == Rol.INSTALADOR).toList();
    }

    @Transactional
    public void programar(Long ordenId, Long usuarioId, LocalDate fecha) {
        if (fecha == null || fecha.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de instalación debe ser hoy o posterior.");
        }
        OrdenTrabajo orden = ordenRepository.findById(ordenId)
                .orElseThrow(() -> new IllegalArgumentException("Orden no encontrada."));
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Instalador no encontrado."));
        if (usuario.getRol() != Rol.INSTALADOR) {
            throw new IllegalArgumentException("Seleccioná una cuenta con rol Instalador.");
        }
        instalacionRepository.save(new Instalacion(orden, usuario, fecha));
    }

    @Transactional
    public void actualizar(Long id, Instalacion.Estado estado, String correo, boolean administrador) {
        Instalacion instalacion = instalacionRepository.buscarParaActualizar(id)
                .orElseThrow(() -> new IllegalArgumentException("Instalación no encontrada."));
        if (!administrador && !instalacion.getInstalador().getCorreo().equals(correo)) {
            throw new AccessDeniedException("Acceso denegado");
        }
        instalacion.actualizar(estado);
    }
}
