package cl.duoc.bff.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * Cliente HTTP hacia el microservicio ms-tickets.
 * Reenvia el mismo token JWT que recibio el BFF (header Authorization), de modo que
 * ms-tickets vuelve a validar el token y los roles con Spring Security.
 * Devuelve el codigo HTTP y el cuerpo tal como responde ms-tickets.
 */
@Component
public class TicketsClient {

    private final RestClient rest;

    public TicketsClient(@Value("${app.ms-tickets.url}") String baseUrl) {
        this.rest = RestClient.builder().baseUrl(baseUrl).build();
    }

    public ResponseEntity<byte[]> get(String path, String token, MultiValueMap<String, String> params) {
        return enviar(HttpMethod.GET, path, token, params, null);
    }

    public ResponseEntity<byte[]> post(String path, String token, MultiValueMap<String, String> params, String jsonBody) {
        return enviar(HttpMethod.POST, path, token, params, jsonBody);
    }

    public ResponseEntity<byte[]> put(String path, String token, String jsonBody) {
        return enviar(HttpMethod.PUT, path, token, null, jsonBody);
    }

    public static MultiValueMap<String, String> params(String... claveValor) {
        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        for (int i = 0; i + 1 < claveValor.length; i += 2) {
            if (claveValor[i + 1] != null) {
                map.add(claveValor[i], claveValor[i + 1]);
            }
        }
        return map;
    }

    private ResponseEntity<byte[]> enviar(HttpMethod metodo, String path, String token,
                                          MultiValueMap<String, String> params, String jsonBody) {
        RestClient.RequestBodySpec req = rest.method(metodo)
                .uri(b -> b.path(path).queryParams(params == null ? new LinkedMultiValueMap<>() : params).build())
                .header(HttpHeaders.AUTHORIZATION, token);
        if (jsonBody != null) {
            req = req.contentType(MediaType.APPLICATION_JSON).body(jsonBody);
        }
        return req.exchange((request, response) -> {
            HttpHeaders headers = new HttpHeaders();
            if (response.getHeaders().getContentType() != null) {
                headers.setContentType(response.getHeaders().getContentType());
            }
            String disposition = response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION);
            if (disposition != null) {
                headers.set(HttpHeaders.CONTENT_DISPOSITION, disposition);
            }
            byte[] cuerpo = response.getBody().readAllBytes();
            return ResponseEntity.status(response.getStatusCode()).headers(headers).body(cuerpo);
        });
    }
}
