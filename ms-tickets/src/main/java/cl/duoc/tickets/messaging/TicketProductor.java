package cl.duoc.tickets.messaging;

import cl.duoc.tickets.dto.TicketMensaje;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * PRODUCTOR: transmite los mensajes de tickets a las dos colas.
 *  - Envia cada ticket a la cola 1 y espera la confirmacion de RabbitMQ.
 *  - Si la publicacion en la cola 1 falla, envia el mensaje a la cola 2 (errores).
 */
@Component
public class TicketProductor {

    private static final Logger log = LoggerFactory.getLogger(TicketProductor.class);
    static final JsonMapper JSON = JsonMapper.builder().build();
    private static final long TIMEOUT_CONFIRMACION_MS = 5000;

    private final RabbitTemplate rabbit;
    private final String exchange;
    private final String routingKey;
    private final String exchangeErrores;
    private final String routingKeyErrores;

    public TicketProductor(RabbitTemplate rabbit,
                           @Value("${app.rabbit.exchange}") String exchange,
                           @Value("${app.rabbit.routing-key}") String routingKey,
                           @Value("${app.rabbit.exchange-errores}") String exchangeErrores,
                           @Value("${app.rabbit.routing-key-errores}") String routingKeyErrores) {
        this.rabbit = rabbit;
        this.exchange = exchange;
        this.routingKey = routingKey;
        this.exchangeErrores = exchangeErrores;
        this.routingKeyErrores = routingKeyErrores;
    }

    /** Publica en la cola 1; si falla, publica en la cola 2. Devuelve la cola donde quedo el mensaje. */
    public String publicar(TicketMensaje mensaje) {
        try {
            enviarConConfirmacion(exchange, routingKey, mensaje, null);
            log.info("Ticket {} ({}) enviado a la cola 1", mensaje.ticketId(), mensaje.operacion());
            return "cola1";
        } catch (Exception e) {
            log.error("Fallo al publicar el ticket {} en la cola 1: {}", mensaje.ticketId(), e.getMessage());
            return enviarAErrores(mensaje, "Fallo al publicar en la cola 1: " + e.getMessage());
        }
    }

    /** Envia el mensaje directamente a la cola 2 (mensajes con error). */
    public String enviarAErrores(TicketMensaje mensaje, String motivo) {
        try {
            enviarConConfirmacion(exchangeErrores, routingKeyErrores, mensaje, motivo);
            log.warn("Ticket {} enviado a la cola 2 de errores. Motivo: {}", mensaje.ticketId(), motivo);
            return "cola2";
        } catch (Exception e) {
            log.error("No se pudo enviar el ticket {} ni a la cola de errores: {}", mensaje.ticketId(), e.getMessage());
            return "sin-cola";
        }
    }

    private void enviarConConfirmacion(String exch, String rk, TicketMensaje mensaje, String motivo) {
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setContentEncoding("UTF-8");
        props.setMessageId(mensaje.messageId());
        props.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        props.setHeader("operacion", mensaje.operacion());
        if (motivo != null) {
            props.setHeader("x-motivo-error", motivo);
        }
        Message msg = new Message(JSON.writeValueAsBytes(mensaje), props);

        rabbit.invoke(ops -> {
            ops.send(exch, rk, msg);
            ops.waitForConfirmsOrDie(TIMEOUT_CONFIRMACION_MS);   // lanza excepcion si RabbitMQ no confirma
            return null;
        });
    }

    // Visible para que el consumidor pueda leer el mismo formato
    static TicketMensaje leer(byte[] body) {
        return JSON.readValue(body, TicketMensaje.class);
    }
}
