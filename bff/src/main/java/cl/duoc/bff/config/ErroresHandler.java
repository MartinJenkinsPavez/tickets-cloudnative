package cl.duoc.bff.config;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

/** Si ms-tickets no responde, el BFF devuelve 503 en JSON en vez de un error 500 generico. */
@RestControllerAdvice
public class ErroresHandler {

    @ExceptionHandler(ResourceAccessException.class)
    public ProblemDetail msTicketsNoDisponible(ResourceAccessException e) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "EL MICROSERVICIO ms-tickets NO ESTA DISPONIBLE: " + e.getMessage());
        p.setTitle("ms-tickets no disponible");
        return p;
    }
}
