package com.transportista.despacho.service;

import com.transportista.despacho.model.GuiaDespacho;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;

/**
 * Servicio generador de PDFs de guías de despacho.
 * Genera un PDF en bytes usando iText (biblioteca incluida en pom.xml).
 */
@Service
public class PdfGeneratorService {

    /**
     * Genera el contenido PDF de una guía de despacho.
     * Retorna los bytes del PDF generado.
     */
    public byte[] generarPdf(GuiaDespacho guia) {
        try (com.itextpdf.kernel.pdf.PdfWriter writer =
                     new com.itextpdf.kernel.pdf.PdfWriter(
                             new java.io.ByteArrayOutputStream())) {

            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            com.itextpdf.kernel.pdf.PdfWriter w =
                    new com.itextpdf.kernel.pdf.PdfWriter(baos);
            com.itextpdf.kernel.pdf.PdfDocument pdfDoc =
                    new com.itextpdf.kernel.pdf.PdfDocument(w);
            com.itextpdf.layout.Document document =
                    new com.itextpdf.layout.Document(pdfDoc);

            // Título
            com.itextpdf.layout.element.Paragraph titulo =
                    new com.itextpdf.layout.element.Paragraph("GUÍA DE DESPACHO")
                    .setBold()
                    .setFontSize(18)
                    .setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER);
            document.add(titulo);

            document.add(new com.itextpdf.layout.element.Paragraph(
                    "N° de Guía: " + guia.getId()).setBold());
            document.add(new com.itextpdf.layout.element.Paragraph(
                    "Fecha: " + guia.getFecha().format(
                            DateTimeFormatter.ofPattern("dd/MM/yyyy"))));
            document.add(new com.itextpdf.layout.element.Paragraph(
                    "Transportista: " + guia.getTransportista()));
            document.add(new com.itextpdf.layout.element.Paragraph(
                    "Destinatario: " + guia.getDestinatario()));
            document.add(new com.itextpdf.layout.element.Paragraph(
                    "Dirección de destino: " + guia.getDireccionDestino()));
            document.add(new com.itextpdf.layout.element.Paragraph(
                    "Descripción de la carga: " + guia.getDescripcionCarga()));
            document.add(new com.itextpdf.layout.element.Paragraph(
                    "Peso total: " + guia.getPesoKg() + " kg"));
            document.add(new com.itextpdf.layout.element.Paragraph(
                    "Estado: " + guia.getEstado()));

            document.add(new com.itextpdf.layout.element.Paragraph(
                    "\n\n_____________________________\nFirma del transportista"));

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Error al generar PDF de guía " + guia.getId(), e);
        }
    }
}
