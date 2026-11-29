
package com.elmolino.demo.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.elmolino.demo.dto.SolicitudVenta;
import com.elmolino.demo.entity.Venta;
import com.elmolino.demo.service.VentaService;


import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import com.elmolino.demo.service.BoletaService;

@RestController
@RequestMapping("/api/ventas")
@CrossOrigin(origins = "*")
public class VentaController {

    private final VentaService ventaService;
    private final BoletaService boletaService;

    public VentaController(VentaService ventaService, BoletaService boletaService) {
        this.ventaService = ventaService;
        this.boletaService = boletaService;
    }

    @PostMapping
    public ResponseEntity<?> registrarVenta(
            @RequestBody SolicitudVenta solicitud) {

        try {
            Venta venta = ventaService.registrarVenta(solicitud);

            return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(venta);

        } catch (IllegalArgumentException e) {

            return ResponseEntity
                .badRequest()
                .body(Map.of("mensaje", e.getMessage()));
        }
    }

    @GetMapping
    public List<Venta> listarVentas() {
        return ventaService.listarVentas();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerVenta(
            @PathVariable Long id) {

        try {
            return ResponseEntity.ok(
                ventaService.obtenerVenta(id)
            );

        } catch (IllegalArgumentException e) {

            return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Map.of("mensaje", e.getMessage()));
        }
    }

    @GetMapping(
    value = "/{id}/boleta",
    produces = MediaType.APPLICATION_PDF_VALUE
        )
        public ResponseEntity<byte[]> obtenerBoleta(
                @PathVariable Long id) {

            byte[] pdf = boletaService.generarBoleta(id);

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"boleta-venta-" + id + ".pdf\""
                    )
                    .body(pdf);
        }
}

