# Plataforma de venta de entradas para eventos (Grupo 27)

Desarrollo Cloud Native (CDY2204), Evaluación Final Transversal.
Integra lo desarrollado en las semanas 6 y 8 (Azure AD, API Gateway, S3, Oracle Cloud y RabbitMQ) en un sistema de microservicios para vender entradas.

**Caso:** la empresa publica eventos con nombre, fecha y precio. El cliente elige un evento y la cantidad de entradas, y recibe un resumen con los detalles del evento, el número de entradas, el precio unitario y el total.

## Arquitectura

```
Postman / Frontend
   │  token JWT (Azure AD / Entra ID, client credentials)
   ▼
Amazon API Gateway (autorizador JWT de Azure AD)
   │
   ▼  EC2 (Docker Compose, desplegado por GitHub Actions)
 ┌──────────────────────────────────────────────────────────────────┐
 │ bff :8081  (Spring Boot + Spring Security)                        │
 │   valida el token y los roles, y reenvía el token a ms-tickets    │
 │        │                                                          │
 │        ▼                                                          │
 │ ms-tickets :8080  (Spring Boot + Spring Security + JPA)           │
 │   ├─ Oracle Cloud Autonomous DB: EVENTOS, COMPRAS, TICKETS,       │
 │   │                               TICKETS_PROCESADOS              │
 │   ├─ Amazon S3: comprobantes de compra y tickets                  │
 │   └─ RabbitMQ (productor y consumidor en Java)                    │
 │                                                                   │
 │ rabbitmq :5672 / :15672                                           │
 │   ├─ tickets.cola1           (compras y operaciones de tickets)   │
 │   └─ tickets.cola2.errores   (dead letter: mensajes con error)    │
 └──────────────────────────────────────────────────────────────────┘
```

## Estructura del repositorio

| Carpeta | Contenido |
|---|---|
| `ms-tickets/` | Microservicio de eventos, compras y tickets (Oracle, S3, productor y consumidor RabbitMQ) |
| `bff/` | Backend for Frontend: puerta de entrada, orquesta las llamadas a ms-tickets y a las colas |
| `db/` | Scripts SQL de Oracle Cloud (tablas, datos de prueba y consultas) |
| `.github/workflows/ci-cd.yml` | Pipeline CI/CD: build con Maven, imágenes en GHCR y despliegue en EC2 |
| `deploy/docker-compose.ec2.yml` | Compose que usa el EC2 (imágenes publicadas por el pipeline) |
| `docker-compose.yml` | Compose para desarrollo local (construye las imágenes) |
| `postman/` | Colección Postman de la EFT (vía BFF) y colecciones anteriores |

## Flujo de una compra (uso de colas)

1. `POST /api/compras` (BFF, **productor**): ms-tickets valida el evento y las entradas disponibles, guarda la compra en Oracle con estado `PENDIENTE`, sube el comprobante a S3 y publica el mensaje en la **cola 1**. Responde con el resumen.
2. `POST /api/colas/consumir` (BFF, **consumidor**): ms-tickets lee la cola 1, guarda cada mensaje en `TICKETS_PROCESADOS` y deja la compra `CONFIRMADA`. Si un mensaje falla, RabbitMQ lo mueve a la **cola 2** y la compra queda `RECHAZADA`. El BFF agrega a la respuesta el estado de ambas colas.

## Roles (Azure AD, claim `roles`)

| Rol | Permite |
|---|---|
| `Tickets.Cliente` | Ver eventos, comprar entradas, ver sus compras y descargar el comprobante |
| `Tickets.Descargar` | Descargar comprobantes y tickets desde S3 |
| `Tickets.Admin` | Agregar y modificar eventos, operar las colas y el resto de los endpoints |

## Endpoints del BFF (puerto 8081)

| Método | Ruta | Descripción | Rol |
|---|---|---|---|
| GET | `/api/eventos?soloDisponibles=true` | Eventos con nombre, fecha y precio | Cliente, Admin |
| GET | `/api/eventos/{id}` | Detalle de un evento | Cliente, Admin |
| POST | `/api/eventos` | Agregar evento | Admin |
| PUT | `/api/eventos/{id}` | Modificar evento | Admin |
| POST | `/api/compras` | Comprar entradas y recibir el resumen (**produce** en la cola 1). `?simularError=true` fuerza un error al consumir | Cliente, Admin |
| GET | `/api/compras?usuario=` | Compras realizadas | Cliente, Admin |
| GET | `/api/compras/{id}` | Resumen de una compra | Cliente, Admin |
| GET | `/api/compras/{id}/comprobante` | Comprobante desde S3 | Cliente, Descargar, Admin |
| POST | `/api/colas/consumir` | **Consume** la cola 1, guarda en Oracle y confirma compras | Admin |
| GET | `/api/colas/estado` | Mensajes pendientes en la cola 1 y la cola 2 | Admin |
| GET | `/api/colas/procesados` | Tabla TICKETS_PROCESADOS | Admin |

Ejemplo de compra:

```json
POST /api/compras
{ "eventoId": 1, "cantidad": 3, "usuario": "cliente@duoc.cl" }
```

```json
{
  "compraId": 7,
  "evento": { "id": 1, "nombre": "Concierto Rock Duoc", "fecha": "2027-03-20T21:00:00", "lugar": "Movistar Arena, Santiago" },
  "usuario": "cliente@duoc.cl",
  "cantidadEntradas": 3,
  "precioUnitario": 25000,
  "total": 75000,
  "estado": "PENDIENTE",
  "comprobanteS3": "compras/concierto-rock-duoc/cliente@duoc.cl/compra-7.txt",
  "colaDestino": "cola1"
}
```

ms-tickets mantiene además los endpoints de las semanas 6 y 8 (`/tickets`, `/cola/...`), documentados en la colección `postman/`.

## Ejecución local

1. Copiar la wallet de Oracle Cloud (descomprimida) en `wallet/`.
2. Copiar `.env.example` como `.env` y completarlo.
3. (Opcional) Ejecutar `db/01_crear_tablas.sql` y `db/02_datos_prueba.sql` en Oracle Cloud. Si no se ejecutan, JPA crea las tablas al iniciar.
4. `docker compose up -d --build`
5. BFF: `http://localhost:8081/api/...`; panel de RabbitMQ: `http://localhost:15672`

## Despliegue (CI/CD)

Cada `push` a `main` ejecuta `.github/workflows/ci-cd.yml`:

1. **build**: compila y empaqueta `ms-tickets` y `bff` con Maven (Java 25).
2. **docker**: construye las imágenes y las publica en `ghcr.io/<usuario>/tickets-ms-tickets` y `ghcr.io/<usuario>/tickets-bff`.
3. **deploy**: copia `deploy/docker-compose.ec2.yml` al EC2 por SSH, descarga las imágenes y levanta los contenedores.

Secrets del repositorio: `EC2_HOST`, `EC2_USER` y `EC2_SSH_KEY`. En el EC2, la carpeta `~/tickets-cloudnative` debe contener `.env` y `wallet/`.

`.env` y `wallet/` están en `.gitignore`: no se suben al repositorio.
