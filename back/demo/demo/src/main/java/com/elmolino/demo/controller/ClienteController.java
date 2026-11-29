
package com.elmolino.demo.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.elmolino.demo.service.DecolectaService;

@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final DecolectaService decolectaService;

    public ClienteController(DecolectaService decolectaService) {
        this.decolectaService = decolectaService;
    }

    @GetMapping("/consulta-dni")
    public ResponseEntity<Map<String, String>> consultarDni(
            @RequestParam String numero) {

        return ResponseEntity.ok(
                decolectaService.consultarDni(numero)
        );
    }
}
