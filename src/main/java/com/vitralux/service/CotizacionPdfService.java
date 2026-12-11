package com.vitralux.service;

import com.vitralux.domain.Cotizacion;
import com.vitralux.domain.DetalleCotizacion;
import com.vitralux.repository.CotizacionRepository;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.Locale;
import org.openpdf.text.Document;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CotizacionPdfService {

    private final CotizacionRepository cotizacionRepository;
    private final MessageSource mensajes;

    public CotizacionPdfService(CotizacionRepository cotizacionRepository, MessageSource mensajes) {
        this.cotizacionRepository = cotizacionRepository;
        this.mensajes = mensajes;
    }

    @Transactional(readOnly = true)
    public byte[] generar(Long id, Locale idioma) {
        Cotizacion cotizacion = cotizacionRepository.findOneById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.A4, 40, 40, 40, 40);
        try {
            PdfWriter.getInstance(documento, salida);
            documento.addTitle("VITRALUX ERP COT-" + id);
            documento.open();
            Font titulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, new Color(23, 55, 85));
            Font normal = FontFactory.getFont(FontFactory.HELVETICA, 11);
            documento.add(new Paragraph("VITRALUX ERP", titulo));
            documento.add(new Paragraph(traducir("pdf.title", idioma) + " COT-" + id, titulo));
            documento.add(new Paragraph(traducir("Cliente", idioma) + " · "
                    + cotizacion.getCliente().getNombre(), normal));
            documento.add(new Paragraph(traducir("Fecha", idioma) + " · " + cotizacion.getFecha(), normal));
            documento.add(new Paragraph(traducir("Estado", idioma) + " · "
                    + traducir(cotizacion.getEstado().name(), idioma), normal));
            documento.add(new Paragraph(" "));

            PdfPTable tabla = new PdfPTable(new float[]{4, 1, 2, 2});
            tabla.setWidthPercentage(100);
            for (String etiqueta : new String[]{"Concepto", "Cantidad", "Precio unitario", "Subtotal"}) {
                PdfPCell celda = new PdfPCell(new Phrase(traducir(etiqueta, idioma), normal));
                celda.setBackgroundColor(new Color(227, 237, 245));
                celda.setPadding(7);
                tabla.addCell(celda);
            }
            tabla.setHeaderRows(1);
            tabla.getDefaultCell().setPadding(6);
            for (DetalleCotizacion detalle : cotizacion.getDetalles()) {
                tabla.addCell(new Phrase(detalle.getConcepto(), normal));
                tabla.addCell(new Phrase(String.valueOf(detalle.getCantidad()), normal));
                tabla.addCell(new Phrase("CRC " + detalle.getPrecioUnitario().toPlainString(), normal));
                tabla.addCell(new Phrase("CRC " + detalle.getSubtotal().toPlainString(), normal));
            }
            documento.add(tabla);
            documento.add(new Paragraph(traducir("Total", idioma) + " · CRC "
                    + cotizacion.getTotal().toPlainString(), titulo));
            documento.add(new Paragraph(traducir("pdf.note", idioma), normal));
        } finally {
            documento.close();
        }
        return salida.toByteArray();
    }

    private String traducir(String clave, Locale idioma) {
        return mensajes.getMessage(clave, null, clave, idioma);
    }
}
