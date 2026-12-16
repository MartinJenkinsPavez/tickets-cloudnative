package cl.duoc.bff;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * BFF (Backend for Frontend) del sistema de venta de entradas.
 * Es la puerta de entrada del frontend / Postman: valida el token de Azure AD,
 * aplica los roles y orquesta las llamadas al microservicio ms-tickets y a sus colas.
 */
@SpringBootApplication
public class BffApplication {

    public static void main(String[] args) {
        SpringApplication.run(BffApplication.class, args);
    }
}
