
package com.elmolino.demo.service;

import java.net.URI;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class BoletaStorageService {

    private final RestClient restClient;
    private final String supabaseUrl;
    private final String bucket;

    public BoletaStorageService(
            RestClient.Builder builder,
            @Value("${supabase.url}") String supabaseUrl,
            @Value("${supabase.service-key}") String serviceKey,
            @Value("${supabase.storage.boletas-bucket}") String bucket) {

        this.supabaseUrl = supabaseUrl.replaceAll("/+$", "");
        this.bucket = bucket;

        this.restClient = builder
                .baseUrl(this.supabaseUrl)
                .defaultHeader("apikey", serviceKey)
                .defaultHeader(
                        "Authorization",
                        "Bearer " + serviceKey
                )
                .build();
    }

    public String guardarBoleta(Long ventaId, byte[] contenido) {

        String nombreArchivo = "venta-" + ventaId + ".pdf";

        try {

            restClient.post()
                    .uri(
                        "/storage/v1/object/{bucket}/{nombre}",
                        bucket,
                        nombreArchivo
                    )
                    .contentType(MediaType.APPLICATION_PDF)
                    .header("x-upsert", "true")
                    .body(contenido)
                    .retrieve()
                    .toBodilessEntity();

            return UriComponentsBuilder
                    .fromUriString(supabaseUrl)
                    .pathSegment(
                            "storage",
                            "v1",
                            "object",
                            "public",
                            bucket,
                            nombreArchivo
                    )
                    .build()
                    .encode()
                    .toUriString();

        } catch (RestClientResponseException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No se pudo almacenar la boleta en Supabase. "
                            + "Código: " + e.getStatusCode(),
                    e
            );
        }
    }
}
