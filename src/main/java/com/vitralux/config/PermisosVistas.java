package com.vitralux.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.ui.Model;

@ControllerAdvice
public class PermisosVistas {

    @ModelAttribute
    public void permisos(HttpServletRequest solicitud, Model model) {
        model.addAttribute("esAdministrador", solicitud.isUserInRole("ADMINISTRADOR"));
        model.addAttribute("esVendedor", solicitud.isUserInRole("VENDEDOR"));
        model.addAttribute("esCompras", solicitud.isUserInRole("COMPRAS"));
        model.addAttribute("esProduccion", solicitud.isUserInRole("PRODUCCION"));
        model.addAttribute("esInstalador", solicitud.isUserInRole("INSTALADOR"));
        model.addAttribute("autenticado", solicitud.getUserPrincipal() != null);
    }
}
