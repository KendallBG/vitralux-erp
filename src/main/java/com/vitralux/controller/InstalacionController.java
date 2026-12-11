package com.vitralux.controller;

import com.vitralux.domain.Instalacion;
import com.vitralux.service.InstalacionService;
import com.vitralux.service.OrdenTrabajoService;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/instalaciones")
public class InstalacionController {

    private final InstalacionService instalacionService;
    private final OrdenTrabajoService ordenService;

    public InstalacionController(InstalacionService instalacionService, OrdenTrabajoService ordenService) {
        this.instalacionService = instalacionService;
        this.ordenService = ordenService;
    }

    @GetMapping
    public String listar(Principal principal, HttpServletRequest solicitud, Model model) {
        model.addAttribute("instalaciones", instalacionService.listar(
                principal.getName(), solicitud.isUserInRole("ADMINISTRADOR")));
        return "instalaciones/lista";
    }

    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("ordenes", ordenService.listar());
        model.addAttribute("instaladores", instalacionService.instaladores());
        model.addAttribute("hoy", LocalDate.now());
        return "instalaciones/formulario";
    }

    @PostMapping("/nueva")
    public String programar(@RequestParam("ordenId") Long ordenId,
                            @RequestParam("usuarioId") Long usuarioId,
                            @RequestParam("fecha") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                            @RequestParam(name = "observaciones", defaultValue = "") String observaciones,
                            Principal principal, RedirectAttributes atributos) {
        try {
            instalacionService.programar(ordenId, usuarioId, fecha, observaciones, principal.getName());
            atributos.addFlashAttribute("mensaje", "Instalación programada.");
            return "redirect:/instalaciones";
        } catch (IllegalArgumentException ex) {
            atributos.addFlashAttribute("error", ex.getMessage());
            atributos.addFlashAttribute("observaciones", observaciones);
            return "redirect:/instalaciones/nueva";
        }
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable("id") Long id, Principal principal,
                          HttpServletRequest solicitud, Model model) {
        cargarDetalle(id, principal, solicitud, model);
        Instalacion instalacion = (Instalacion) model.getAttribute("instalacion");
        cargarFormulario(model, instalacion.getEstado(), instalacion.getObservaciones(),
                instalacion.getPendientes(), instalacion.getIncidencias(), instalacion.getGarantia());
        return "instalaciones/detalle";
    }

    @PostMapping("/{id}/seguimiento")
    public String guardarSeguimiento(@PathVariable("id") Long id,
                                      @RequestParam("estado") Instalacion.Estado estado,
                                      @RequestParam(name = "observaciones", defaultValue = "") String observaciones,
                                      @RequestParam(name = "pendientes", defaultValue = "") String pendientes,
                                      @RequestParam(name = "incidencias", defaultValue = "") String incidencias,
                                      @RequestParam(name = "garantia", defaultValue = "") String garantia,
                                      Principal principal, HttpServletRequest solicitud,
                                      Model model, RedirectAttributes atributos) {
        try {
            instalacionService.actualizar(id, estado, observaciones, pendientes, incidencias, garantia,
                    principal.getName(), solicitud.isUserInRole("ADMINISTRADOR"));
            atributos.addFlashAttribute("mensaje", "installation.saved");
            return "redirect:/instalaciones/" + id;
        } catch (IllegalArgumentException ex) {
            cargarDetalle(id, principal, solicitud, model);
            cargarFormulario(model, estado, observaciones, pendientes, incidencias, garantia);
            model.addAttribute("error", ex.getMessage());
            return "instalaciones/detalle";
        }
    }

    @PostMapping("/{id}/estado")
    public String actualizar(@PathVariable("id") Long id,
                             @RequestParam("estado") Instalacion.Estado estado,
                             Principal principal, HttpServletRequest solicitud,
                             RedirectAttributes atributos) {
        try {
            instalacionService.actualizar(id, estado, principal.getName(),
                    solicitud.isUserInRole("ADMINISTRADOR"));
            atributos.addFlashAttribute("mensaje", "Estado de instalación actualizado.");
        } catch (IllegalArgumentException ex) {
            atributos.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/instalaciones";
    }

    private void cargarDetalle(Long id, Principal principal, HttpServletRequest solicitud, Model model) {
        InstalacionService.Ficha ficha;
        try {
            ficha = instalacionService.consultar(id, principal.getName(),
                    solicitud.isUserInRole("ADMINISTRADOR"));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage());
        }
        model.addAttribute("instalacion", ficha.instalacion());
        model.addAttribute("historial", ficha.historial());
        model.addAttribute("estados", Instalacion.Estado.values());
    }

    private void cargarFormulario(Model model, Instalacion.Estado estado, String observaciones,
                                  String pendientes, String incidencias, String garantia) {
        model.addAttribute("estadoSeleccionado", estado);
        model.addAttribute("observaciones", observaciones);
        model.addAttribute("pendientes", pendientes);
        model.addAttribute("incidencias", incidencias);
        model.addAttribute("garantia", garantia);
    }
}
