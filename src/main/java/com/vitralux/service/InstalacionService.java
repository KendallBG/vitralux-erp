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

    public record Ficha(Instalacion instalacion, List<SeguimientoInstalacion> historial) {
    }

    private final InstalacionRepository instalacionRepository;
    private final OrdenTrabajoRepository ordenRepository;
    private final UsuarioRepository usuarioRepository;
    private final SeguimientoInstalacionRepository seguimientoRepository;

    public InstalacionService(InstalacionRepository instalacionRepository,
                              OrdenTrabajoRepository ordenRepository,
                              UsuarioRepository usuarioRepository,
                              SeguimientoInstalacionRepository seguimientoRepository) {
        this.instalacionRepository = instalacionRepository;
        this.ordenRepository = ordenRepository;
        this.usuarioRepository = usuarioRepository;
        this.seguimientoRepository = seguimientoRepository;
    }

    public List<Instalacion> listar(String correo, boolean administrador) {
        return administrador ? instalacionRepository.findAllByOrderByFechaAscIdAsc()
                : instalacionRepository.findByInstalador_CorreoOrderByFechaAscIdAsc(correo);
    }

    @Transactional(readOnly = true)
    public Ficha consultar(Long id, String correo, boolean administrador) {
        Instalacion instalacion = instalacionRepository.findOneById(id)
                .orElseThrow(() -> new IllegalArgumentException("Instalación no encontrada."));
        verificarAcceso(instalacion, correo, administrador);
        return new Ficha(instalacion,
                seguimientoRepository.findByInstalacion_IdOrderByRegistradoEnDescIdDesc(id));
    }

    public List<Usuario> instaladores() {
        return usuarioRepository.findAllByOrderByNombreAsc().stream()
                .filter(usuario -> usuario.getRol() == Rol.INSTALADOR).toList();
    }

    @Transactional
    public void programar(Long ordenId, Long usuarioId, LocalDate fecha) {
        programar(ordenId, usuarioId, fecha, "", "Sistema");
    }

    @Transactional
    public void programar(Long ordenId, Long usuarioId, LocalDate fecha,
                          String observaciones, String responsable) {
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
        Instalacion instalacion = new Instalacion(orden, usuario, fecha);
        instalacion.actualizar(Instalacion.Estado.PROGRAMADA, observaciones, "", "", "");
        instalacionRepository.save(instalacion);
        seguimientoRepository.save(new SeguimientoInstalacion(instalacion, responsable));
    }

    @Transactional
    public void actualizar(Long id, Instalacion.Estado estado, String correo, boolean administrador) {
        Instalacion instalacion = buscarParaActualizar(id, correo, administrador);
        instalacion.actualizar(estado);
        seguimientoRepository.save(new SeguimientoInstalacion(instalacion, correo));
    }

    @Transactional
    public void actualizar(Long id, Instalacion.Estado estado, String observaciones,
                           String pendientes, String incidencias, String garantia,
                           String correo, boolean administrador) {
        Instalacion instalacion = buscarParaActualizar(id, correo, administrador);
        instalacion.actualizar(estado, observaciones, pendientes, incidencias, garantia);
        seguimientoRepository.save(new SeguimientoInstalacion(instalacion, correo));
    }

    private Instalacion buscarParaActualizar(Long id, String correo, boolean administrador) {
        Instalacion instalacion = instalacionRepository.buscarParaActualizar(id)
                .orElseThrow(() -> new IllegalArgumentException("Instalación no encontrada."));
        verificarAcceso(instalacion, correo, administrador);
        return instalacion;
    }

    private void verificarAcceso(Instalacion instalacion, String correo, boolean administrador) {
        if (!administrador && !instalacion.getInstalador().getCorreo().equals(correo)) {
            throw new AccessDeniedException("Acceso denegado");
        }
    }
}
