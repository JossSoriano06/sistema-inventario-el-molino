
package com.elmolino.demo.service;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import org.springframework.web.multipart.MultipartFile;

@Service
public class ProductoImagenService {

    private final RestClient restClient;
    private final String supabaseUrl;
    private final String serviceKey;
    private final String bucket;

    public ProductoImagenService(
            RestClient.Builder restClientBuilder,
            @Value("${supabase.url}") String supabaseUrl,
            @Value("${supabase.service-key}") String serviceKey,
            @Value("${supabase.storage.bucket}") String bucket) {

        this.supabaseUrl = supabaseUrl.replaceAll("/+$", "");
        this.serviceKey = serviceKey;
        this.bucket = bucket;

        this.restClient = restClientBuilder
                .baseUrl(this.supabaseUrl)
                .defaultHeader("apikey", this.serviceKey)
                .defaultHeader(
                        "Authorization",
                        "Bearer " + this.serviceKey
                )
                .build();
    }

    public String guardarImagen(MultipartFile archivo) {

        if (archivo == null || archivo.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debes seleccionar una imagen."
            );
        }

        String tipo = archivo.getContentType();

        String extension;

        if ("image/jpeg".equals(tipo)) {
            extension = ".jpg";
        } else if ("image/png".equals(tipo)) {
            extension = ".png";
        } else if ("image/webp".equals(tipo)) {
            extension = ".webp";
        } else {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Solo se permiten imágenes JPG, PNG o WEBP."
            );
        }

        if (archivo.getSize() > 5 * 1024 * 1024) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La imagen no debe superar los 5 MB."
            );
        }

        String nombreArchivo = UUID.randomUUID() + extension;

        try {
            restClient.post()
                    .uri("/storage/v1/object/{bucket}/{nombre}",
                            bucket, nombreArchivo)
                    .contentType(MediaType.parseMediaType(tipo))
                    .header("x-upsert", "false")
                    .body(archivo.getBytes())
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
                    "Supabase no pudo almacenar la imagen. "
                            + "Código: " + e.getStatusCode(),
                    e
            );
        } catch (java.io.IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo leer la imagen.",
                    e
            );
        }
    }

    public void eliminarImagen(String imagenUrl) {

        if (imagenUrl == null || imagenUrl.isBlank()) {
            return;
        }

        // Las rutas locales antiguas no pertenecen a Storage.
        if (imagenUrl.startsWith("/uploads/productos/")) {
            return;
        }

        String prefijo = "/storage/v1/object/public/"
                + bucket + "/";

        try {
            URI uri = URI.create(imagenUrl);

            // Solo eliminar archivos de nuestro propio proyecto
            if (!supabaseUrl.equals(
                    uri.getScheme() + "://" + uri.getAuthority())) {
                return;
            }

            String ruta = uri.getPath();

            if (ruta == null || !ruta.startsWith(prefijo)) {
                return;
            }

            String nombreArchivo =
                    ruta.substring(prefijo.length());

            if (nombreArchivo.isBlank()
                    || nombreArchivo.contains("/")
                    || nombreArchivo.contains("\\")
                    || nombreArchivo.equals(".")
                    || nombreArchivo.equals("..")) {
                return;
            }

           
                    
            restClient.method(HttpMethod.DELETE)
                    .uri("/storage/v1/object/{bucket}", bucket)
                    .header("Content-Type", "application/json")
                    .body(Map.of(
                            "prefixes",
                            List.of(nombreArchivo)
                    ))
                    .retrieve()
                    .toBodilessEntity();



        } catch (RestClientResponseException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No se pudo eliminar la imagen de Supabase.",
                    e
            );
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La URL de la imagen no es válida.",
                    e
            );
        }
    }
}
