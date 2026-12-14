# Sistema de Gestión de Reservas de Eventos con Tickets (Grupo 27)

Desarrollo Cloud Native (CDY2204): Semana 8, sistema asíncrono con colas.

## Arquitectura

```
Postman ──JWT (Azure AD)──> API Gateway (autorizador JWT) ──> EC2
                                                              └─ Docker
                                                                 ├─ tickets (Spring Boot + Spring Security)
                                                                 │     ├─ Oracle Cloud (TICKETS, TICKETS_PROCESADOS)
                                                                 │     └─ Amazon S3 (tickets/<evento>/<usuario>/ticket-<id>.txt)
                                                                 └─ rabbitmq
                                                                       ├─ tickets.cola1           (cola 1)
                                                                       └─ tickets.cola2.errores   (cola 2: mensajes con error)
```

* **Productor** (`TicketProductor`): cada vez que se crea, modifica o elimina un ticket, publica un mensaje en la **cola 1** y espera la confirmación de RabbitMQ. Si la publicación falla, el mensaje se envía a la **cola 2**.
* **Consumidor** (`TicketConsumidor`): el endpoint `POST /cola/consumir` lee los mensajes de la cola 1 y los guarda en Oracle Cloud, en la tabla **TICKETS_PROCESADOS** (distinta de la tabla TICKETS). Si un mensaje falla, se rechaza y RabbitMQ lo mueve a la cola 2 (*dead letter exchange*).

## Roles (Azure AD, claim `roles`)

| Rol | Permite |
|---|---|
| `Tickets.Descargar` | Solo los endpoints de descarga (`GET /tickets/descargar`, `GET /tickets/{id}/descargar`) |
| `Tickets.Admin` | Todos los demás endpoints |

## Endpoints

| Método | Ruta | Descripción | Rol |
|---|---|---|---|
| POST | `/tickets` | Generar ticket (sube a S3 y envía a la cola 1). `?simularError=true` fuerza un error al consumirlo | Admin |
| GET | `/tickets` | Listar (`?usuario=&evento=`) | Admin |
| GET | `/tickets/{id}` | Obtener ticket | Admin |
| PUT | `/tickets/{id}` | Modificar detalles del ticket | Admin |
| DELETE | `/tickets/{id}` | Eliminar ticket | Admin |
| POST | `/tickets/{id}/s3` | Subir ticket a S3 | Admin |
| GET | `/tickets/estadisticas` | Estadísticas de ventas y reservas por evento | Admin |
| GET | `/tickets/{id}/descargar` | Descargar un ticket desde S3 | Descargar |
| GET | `/tickets/descargar?usuario=&evento=` | Descargar los tickets de un usuario o evento (.zip) | Descargar |
| POST | `/cola/consumir` | Consumir la cola 1 y guardar en Oracle | Admin |
| GET | `/cola/procesados` | Ver la tabla TICKETS_PROCESADOS | Admin |
| GET | `/cola/estado` | Mensajes pendientes en la cola 1 y la cola 2 | Admin |

## Ejecución

1. Copiar la wallet de Oracle Cloud (descomprimida) en `wallet/`.
2. Copiar `.env.example` como `.env` y completarlo.
3. `docker compose up -d --build`
4. Panel de RabbitMQ: `http://<host>:15672`

`.env` y `wallet/` están en `.gitignore`: no se suben al repositorio.
