
package com.elmolino.demo.service;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.elmolino.demo.entity.DetalleVenta;
import com.elmolino.demo.entity.Venta;
import com.elmolino.demo.repository.VentaRepository;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfWriter;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BoletaService {

    private final VentaRepository ventaRepository;
    private final BoletaStorageService storageService;

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public BoletaService(
            VentaRepository ventaRepository,
            BoletaStorageService storageService) {

        this.ventaRepository = ventaRepository;
        this.storageService = storageService;
    }

    @Transactional
    public byte[] generarBoleta(Long ventaId) {

        Venta venta = ventaRepository.findById(ventaId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "No existe la venta solicitada."
                        )
                );

        try {

            ByteArrayOutputStream salida =
                    new ByteArrayOutputStream();

            Document documento = new Document(
                    PageSize.A4,
                    45,
                    45,
                    45,
                    45
            );

            PdfWriter.getInstance(documento, salida);

            documento.open();

            Font titulo = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    20
            );

            Font subtitulo = FontFactory.getFont(
                    FontFactory.HELVETICA,
                    10
            );

            Font encabezado = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    10
            );

            Font normal = FontFactory.getFont(
                    FontFactory.HELVETICA,
                    10
            );

            Font totalFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    14
            );

            // Encabezado
            Paragraph nombreEmpresa = new Paragraph(
                    "PASTELERÍA EL MOLINO",
                    titulo
            );

            nombreEmpresa.setAlignment(Element.ALIGN_CENTER);
            documento.add(nombreEmpresa);

            Paragraph tituloBoleta = new Paragraph(
                    "BOLETA INTERNA DE VENTA",
                    subtitulo
            );

            tituloBoleta.setAlignment(Element.ALIGN_CENTER);
            tituloBoleta.setSpacingAfter(20);

            documento.add(tituloBoleta);

            // Datos de la venta
            documento.add(new Paragraph(
                    "BOLETA N.º " + venta.getId(),
                    encabezado
            ));

            documento.add(new Paragraph(
                    "Fecha: " +
                    venta.getFecha().format(FORMATO_FECHA),
                    normal
            ));

            String cliente = venta.getClienteNombre();

            if (cliente == null || cliente.isBlank()) {
                cliente = "Cliente no identificado";
            }

            documento.add(new Paragraph(
                    "Cliente: " + cliente,
                    normal
            ));

            documento.add(new Paragraph(" "));

            // Tabla de productos
            PdfPTable tabla = new PdfPTable(
                    new float[]{4, 1, 2, 2}
            );

            tabla.setWidthPercentage(100);
            tabla.setSpacingBefore(10);
            tabla.setSpacingAfter(15);

            agregarCelda(tabla, "Producto", encabezado);
            agregarCelda(tabla, "Cant.", encabezado);
            agregarCelda(tabla, "Precio", encabezado);
            agregarCelda(tabla, "Subtotal", encabezado);

            for (DetalleVenta detalle : venta.getDetalles()) {

                agregarCelda(
                        tabla,
                        detalle.getProducto().getNombre(),
                        normal
                );

                agregarCelda(
                        tabla,
                        String.valueOf(detalle.getCantidad()),
                        normal
                );

                agregarCelda(
                        tabla,
                        "S/ " + detalle.getPrecioUnitario(),
                        normal
                );

                agregarCelda(
                        tabla,
                        "S/ " + detalle.getSubtotal(),
                        normal
                );
            }

            documento.add(tabla);

            // Total
            Paragraph total = new Paragraph(
                    "TOTAL: S/ " + venta.getTotal(),
                    totalFont
            );

            total.setAlignment(Element.ALIGN_RIGHT);
            total.setSpacingBefore(10);

            documento.add(total);

            // Pie de página
            Paragraph pie = new Paragraph(
                    "\nDocumento interno generado por el "
                    + "Sistema de Inventario y Ventas "
                    + "- Pastelería El Molino.\n"
                    + "Este documento no constituye un "
                    + "comprobante electrónico autorizado por SUNAT.",
                    subtitulo
            );

            pie.setAlignment(Element.ALIGN_CENTER);
            pie.setSpacingBefore(35);

            documento.add(pie);

            documento.close();

            byte[] pdf = salida.toByteArray();

            // Guardar el archivo generado en Supabase.
            String url = storageService.guardarBoleta(
                    venta.getId(),
                    pdf
            );

            venta.setBoletaUrl(url);

            ventaRepository.save(venta);

            return pdf;

        } catch (DocumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo generar el documento PDF.",
                    e
            );
        }
    }

    private void agregarCelda(
            PdfPTable tabla,
            String texto,
            Font fuente) {

        PdfPCell celda = new PdfPCell(
                new Phrase(
                        texto == null ? "" : texto,
                        fuente
                )
        );

        celda.setPadding(8);
        celda.setVerticalAlignment(Element.ALIGN_MIDDLE);

        tabla.addCell(celda);
    }
}

