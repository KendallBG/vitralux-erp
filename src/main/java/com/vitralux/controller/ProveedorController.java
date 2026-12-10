package com.vitralux.controller;

import com.vitralux.domain.Proveedor;
import com.vitralux.service.ProveedorService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/proveedores")
public class ProveedorController {

    private final ProveedorService proveedorService;

    public ProveedorController(ProveedorService proveedorService) {
        this.proveedorService = proveedorService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("proveedores", proveedorService.listar());
        return "proveedores/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("proveedor", new Proveedor());
        return "proveedores/formulario";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable("id") Long id, Model model) {
        model.addAttribute("proveedor", proveedorService.buscar(id));
        model.addAttribute("proveedorId", id);
        return "proveedores/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam(name = "id", required = false) Long id,
                          @ModelAttribute("proveedor") Proveedor proveedor,
                          Model model, RedirectAttributes atributos) {
        try {
            proveedorService.guardar(id, proveedor);
            atributos.addFlashAttribute("mensaje", "Proveedor guardado.");
            return "redirect:/proveedores";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("proveedorId", id);
            model.addAttribute("error", ex.getMessage());
            return "proveedores/formulario";
        }
    }
}
