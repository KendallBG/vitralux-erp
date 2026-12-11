package com.vitralux.controller;

import com.vitralux.domain.Rol;
import com.vitralux.service.PanelService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class InicioController {

    private final PanelService panelService;

    public InicioController(PanelService panelService) {
        this.panelService = panelService;
    }

    @GetMapping("/")
    public String mostrarInicio(Authentication autenticacion, Model model) {
        String autoridad = autenticacion.getAuthorities().iterator().next().getAuthority();
        Rol rol = Rol.valueOf(autoridad.substring("ROLE_".length()));
        model.addAttribute("panel", panelService.consultar(rol, autenticacion.getName()));
        return "index";
    }
}
