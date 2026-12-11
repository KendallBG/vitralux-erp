package com.vitralux.controller;

import com.vitralux.service.ReporteService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/reportes")
public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @GetMapping
    public String consultar(
            @RequestParam(name = "desde", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(name = "hasta", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(name = "pendientes", defaultValue = "false") boolean pendientes,
            Model model) {
        LocalDate inicio = desde == null ? LocalDate.now().withDayOfMonth(1) : desde;
        LocalDate fin = hasta == null ? LocalDate.now() : hasta;
        model.addAttribute("desde", inicio);
        model.addAttribute("hasta", fin);
        model.addAttribute("pendientes", pendientes);
        try {
            model.addAttribute("reporte", reporteService.consultar(inicio, fin, pendientes));
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
        }
        return "reportes/lista";
    }
}
