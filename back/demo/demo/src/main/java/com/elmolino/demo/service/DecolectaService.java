
package com.elmolino.demo.service;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DecolectaService {

    private final RestClient restClient;

    public DecolectaService(
            RestClient.Builder builder,
            @Value("${decolecta.api-key}") String apiKey) {

        this.restClient = builder
                .baseUrl("https://api.decolecta.com")
                .defaultHeader(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + apiKey
                )
                .defaultHeader(
                        HttpHeaders.CONTENT_TYPE,
                        MediaType.APPLICATION_JSON_VALUE
                )
                .build();
    }

    public Map<String, String> consultarDni(String numero) {

        if (numero == null || !numero.matches("\\d{8}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El DNI debe contener exactamente 8 dígitos."
            );
        }

        try {

            DecolectaRespuesta respuesta = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/v1/reniec/dni")
                            .queryParam("numero", numero)
                            .build())
                    .retrieve()
                    .body(DecolectaRespuesta.class);

            if (respuesta == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Decolecta no devolvió información."
                );
            }

            String nombreCompleto = String.join(
                    " ",
                    respuesta.getFirstName(),
                    respuesta.getFirstLastName(),
                    respuesta.getSecondLastName()
            ).trim();

            if (nombreCompleto.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontró el nombre del cliente."
                );
            }

            return Map.of(
                    "nombreCompleto", nombreCompleto
            );

        } catch (RestClientResponseException e) {

            if (e.getStatusCode().value() == 404) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontró información para ese DNI."
                );
            }

            if (e.getStatusCode().value() == 401
                    || e.getStatusCode().value() == 403) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "La autenticación con Decolecta no fue aceptada."
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Error al consultar los datos en Decolecta.",
                    e
            );
        }
    }

    public static class DecolectaRespuesta {

        private String first_name;
        private String first_last_name;
        private String second_last_name;

        public String getFirstName() {
            return first_name;
        }

        public void setFirst_name(String first_name) {
            this.first_name = first_name;
        }

        public String getFirstLastName() {
            return first_last_name;
        }

        public void setFirst_last_name(String first_last_name) {
            this.first_last_name = first_last_name;
        }

        public String getSecondLastName() {
            return second_last_name;
        }

        public void setSecond_last_name(String second_last_name) {
            this.second_last_name = second_last_name;
        }
    }
}
