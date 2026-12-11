package com.vitralux.controller;

import com.vitralux.domain.Instalacion;
import com.vitralux.service.InstalacionService;
import com.vitralux.service.OrdenTrabajoService;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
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
                            RedirectAttributes atributos) {
        try {
            instalacionService.programar(ordenId, usuarioId, fecha);
            atributos.addFlashAttribute("mensaje", "Instalación programada.");
            return "redirect:/instalaciones";
        } catch (IllegalArgumentException ex) {
            atributos.addFlashAttribute("error", ex.getMessage());
            return "redirect:/instalaciones/nueva";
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
}
