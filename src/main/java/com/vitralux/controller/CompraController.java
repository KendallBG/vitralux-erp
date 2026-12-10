package com.vitralux.controller;

import com.vitralux.domain.Compra;
import com.vitralux.service.CompraService;
import com.vitralux.service.InventarioService;
import com.vitralux.service.ProveedorService;
import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/compras")
public class CompraController {

    private final CompraService compraService;
    private final ProveedorService proveedorService;
    private final InventarioService inventarioService;

    public CompraController(CompraService compraService, ProveedorService proveedorService,
                            InventarioService inventarioService) {
        this.compraService = compraService;
        this.proveedorService = proveedorService;
        this.inventarioService = inventarioService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("compras", compraService.listar());
        return "compras/lista";
    }

    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("proveedores", proveedorService.listar());
        model.addAttribute("materiales", inventarioService.listar());
        model.addAttribute("solicitud", UUID.randomUUID().toString());
        return "compras/formulario";
    }

    @PostMapping("/nueva")
    public String registrar(@RequestParam("proveedorId") Long proveedorId,
                            @RequestParam(name = "materialId", required = false) List<Long> materiales,
                            @RequestParam(name = "cantidad", required = false) List<BigDecimal> cantidades,
                            @RequestParam(name = "costo", required = false) List<BigDecimal> costos,
                            @RequestParam("solicitud") String solicitud,
                            Principal principal, RedirectAttributes atributos) {
        try {
            Compra compra = compraService.registrar(
                    proveedorId, materiales, cantidades, costos, solicitud, principal.getName());
            return "redirect:/compras/" + compra.getId();
        } catch (DataIntegrityViolationException ex) {
            Compra existente = compraService.buscarSolicitud(solicitud).orElseThrow(() -> ex);
            return "redirect:/compras/" + existente.getId();
        } catch (IllegalArgumentException ex) {
            atributos.addFlashAttribute("error", ex.getMessage());
            return "redirect:/compras/nueva";
        }
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable("id") Long id, Model model) {
        model.addAttribute("compra", compraService.buscar(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
        return "compras/detalle";
    }
}
