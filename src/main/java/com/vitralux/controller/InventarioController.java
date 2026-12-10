package com.vitralux.controller;

import com.vitralux.domain.MovimientoInventario;
import com.vitralux.service.InventarioService;
import java.math.BigDecimal;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/inventario")
public class InventarioController {

    private final InventarioService inventarioService;

    public InventarioController(InventarioService inventarioService) {
        this.inventarioService = inventarioService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("materiales", inventarioService.listar());
        model.addAttribute("movimientos", inventarioService.listarMovimientos());
        return "inventario/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo() {
        return "inventario/formulario";
    }

    @PostMapping("/nuevo")
    public String registrar(@RequestParam("nombre") String nombre,
                            @RequestParam("unidad") String unidad,
                            @RequestParam("existencia") BigDecimal existencia,
                            Principal principal, Model model, RedirectAttributes atributos) {
        try {
            inventarioService.registrarMaterial(nombre, unidad, existencia, principal.getName());
            atributos.addFlashAttribute("mensaje", "Material registrado.");
            return "redirect:/inventario";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("nombre", nombre);
            model.addAttribute("unidad", unidad);
            model.addAttribute("existencia", existencia);
            return "inventario/formulario";
        }
    }

    @GetMapping("/movimiento")
    public String mostrarMovimiento(Model model) {
        model.addAttribute("materiales", inventarioService.listar());
        return "inventario/movimiento";
    }

    @PostMapping("/movimiento")
    public String mover(@RequestParam("materialId") Long materialId,
                        @RequestParam("tipo") MovimientoInventario.Tipo tipo,
                        @RequestParam("cantidad") BigDecimal cantidad,
                        @RequestParam("motivo") String motivo,
                        Principal principal, RedirectAttributes atributos) {
        try {
            inventarioService.mover(materialId, tipo, cantidad, motivo, principal.getName());
            atributos.addFlashAttribute("mensaje", "Movimiento registrado.");
            return "redirect:/inventario";
        } catch (IllegalArgumentException ex) {
            atributos.addFlashAttribute("error", ex.getMessage());
            return "redirect:/inventario/movimiento";
        }
    }
}
