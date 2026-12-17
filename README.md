# Venta de entradas para eventos - Grupo 27

Desarrollo Cloud Native (CDY2204) - Evaluación Final Transversal.
Integrantes: Joel Ahumada · Martín Jenkins

Seguimos el proyecto de tickets de las semanas 6 y 8 y lo adaptamos al caso de la EFT: la empresa publica eventos (nombre, fecha y precio) y el cliente elige un evento y la cantidad de entradas. Como respuesta recibe un resumen con el evento, el número de entradas, el precio unitario y el total.

## Arquitectura

```
Postman --(token Azure AD)--> API Gateway --> EC2 (Docker Compose)
                                               ├─ bff (8081)
                                               ├─ ms-tickets (8080) -> Oracle Cloud y S3
                                               └─ rabbitmq (cola 1 y cola 2)
```

* **bff**: es la entrada del sistema. Valida el token y los roles, y le pasa las llamadas a ms-tickets.
* **ms-tickets**: eventos, compras y tickets. Guarda en Oracle, sube los comprobantes a S3 y tiene el productor y el consumidor de RabbitMQ.
* **rabbitmq**: `tickets.cola1` recibe las compras y `tickets.cola2.errores` guarda los mensajes que fallan.

## Carpetas

* `ms-tickets/` y `bff/`: los dos microservicios (Spring Boot).
* `db/`: scripts de Oracle (tablas, datos de prueba y consultas).
* `.github/workflows/ci-cd.yml`: pipeline de GitHub Actions.
* `deploy/docker-compose.ec2.yml`: compose que usa el EC2.
* `postman/`: colección de pruebas.

## Roles (Azure AD)

* `Tickets.Cliente`: ver eventos, comprar y descargar su comprobante.
* `Tickets.Descargar`: descargar comprobantes y tickets.
* `Tickets.Admin`: agregar eventos, consumir la cola y el resto.

## Endpoints del BFF

| Método | Ruta | Rol |
|---|---|---|
| GET | `/api/eventos` | Cliente, Admin |
| GET | `/api/eventos/{id}` | Cliente, Admin |
| POST | `/api/eventos` | Admin |
| PUT | `/api/eventos/{id}` | Admin |
| POST | `/api/compras` (manda la compra a la cola 1) | Cliente, Admin |
| GET | `/api/compras` y `/api/compras/{id}` | Cliente, Admin |
| GET | `/api/compras/{id}/comprobante` (desde S3) | Cliente, Descargar, Admin |
| POST | `/api/colas/consumir` (lee la cola 1 y guarda en Oracle) | Admin |
| GET | `/api/colas/estado` y `/api/colas/procesados` | Admin |

Ejemplo de compra: `POST /api/compras` con `{ "eventoId": 1, "cantidad": 3, "usuario": "cliente@duoc.cl" }`.
Responde el resumen con el evento, `cantidadEntradas`, `precioUnitario`, `total` y la cola a la que se envió.

Los endpoints de las semanas anteriores (`/tickets`, `/cola/...`) siguen funcionando en ms-tickets.

## Cómo ejecutarlo en local

1. Copiar la wallet de Oracle en `wallet/` y crear el `.env` a partir de `.env.example`.
2. `docker compose up -d --build`
3. BFF en `http://localhost:8081`, panel de RabbitMQ en `http://localhost:15672`.

## Despliegue

Cada push a `main` ejecuta el pipeline: compila los dos microservicios, sube las imágenes a GitHub Container Registry y las levanta en el EC2 por SSH.
Necesita los secrets `EC2_HOST`, `EC2_USER` y `EC2_SSH_KEY`, y en el EC2 la carpeta `~/tickets-cloudnative` con el `.env` y la `wallet/`.

El `.env` y la `wallet/` no se suben a GitHub.
