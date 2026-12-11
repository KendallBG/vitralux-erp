package com.vitralux.controller;

import com.vitralux.service.CotizacionPdfService;
import java.util.Locale;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class CotizacionPdfController {

    private final CotizacionPdfService pdfService;

    public CotizacionPdfController(CotizacionPdfService pdfService) {
        this.pdfService = pdfService;
    }

    @GetMapping("/cotizaciones/{id}/pdf")
    public ResponseEntity<byte[]> descargar(@PathVariable("id") Long id, Locale idioma) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("VITRALUX_COT-" + id + ".pdf").build().toString())
                .body(pdfService.generar(id, idioma));
    }
}
