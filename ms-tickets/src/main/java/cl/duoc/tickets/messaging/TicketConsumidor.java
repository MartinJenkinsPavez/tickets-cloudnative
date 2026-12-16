package cl.duoc.tickets.messaging;

import cl.duoc.tickets.dto.EstadoColas;
import cl.duoc.tickets.dto.ResultadoConsumo;
import cl.duoc.tickets.dto.TicketMensaje;
import cl.duoc.tickets.model.EstadoCompra;
import cl.duoc.tickets.model.TicketProcesado;
import cl.duoc.tickets.repository.CompraRepository;
import cl.duoc.tickets.repository.TicketProcesadoRepository;
import com.rabbitmq.client.GetResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.QueueInformation;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * CONSUMIDOR: lee los mensajes pendientes de la cola 1 y los guarda en Oracle Cloud
 * (tabla TICKETS_PROCESADOS).
 *  - Si el mensaje se procesa bien  -> ACK (se elimina de la cola 1).
 *  - Si el mensaje falla             -> REJECT sin reencolar; RabbitMQ lo mueve a la
 *                                      cola 2 gracias al dead letter exchange.
 *  - EFT: si el mensaje es una COMPRA, la compra pasa a CONFIRMADA (o RECHAZADA si falla).
 */
@Component
public class TicketConsumidor {

    private static final Logger log = LoggerFactory.getLogger(TicketConsumidor.class);

    private final RabbitTemplate rabbit;
    private final AmqpAdmin amqpAdmin;
    private final TicketProcesadoRepository repo;
    private final CompraRepository compraRepo;
    private final String cola1;
    private final String cola2;

    public TicketConsumidor(RabbitTemplate rabbit, AmqpAdmin amqpAdmin, TicketProcesadoRepository repo,
                            CompraRepository compraRepo,
                            @Value("${app.rabbit.cola1}") String cola1,
                            @Value("${app.rabbit.cola2}") String cola2) {
        this.rabbit = rabbit;
        this.amqpAdmin = amqpAdmin;
        this.repo = repo;
        this.compraRepo = compraRepo;
        this.cola1 = cola1;
        this.cola2 = cola2;
    }

    private record Resultado(boolean vacio, TicketProcesado guardado, String error) {}

    public ResultadoConsumo consumirCola1(int maximo) {
        List<TicketProcesado> guardados = new ArrayList<>();
        List<String> errores = new ArrayList<>();
        int leidos = 0;

        for (int i = 0; i < maximo; i++) {
            Resultado r = rabbit.execute(channel -> {
                GetResponse resp = channel.basicGet(cola1, false);   // sin auto-ack
                if (resp == null) {
                    return new Resultado(true, null, null);
                }
                long tag = resp.getEnvelope().getDeliveryTag();
                try {
                    TicketProcesado tp = procesar(resp.getBody());
                    channel.basicAck(tag, false);
                    return new Resultado(false, tp, null);
                } catch (Exception e) {
                    // requeue=false -> RabbitMQ lo envia a la cola 2 (dead letter)
                    channel.basicReject(tag, false);
                    marcarCompraRechazada(resp.getBody());
                    String msg = "Mensaje " + resp.getProps().getMessageId() + " enviado a la cola 2: " + e.getMessage();
                    log.warn(msg);
                    return new Resultado(false, null, msg);
                }
            });

            if (r == null || r.vacio()) break;
            leidos++;
            if (r.guardado() != null) guardados.add(r.guardado());
            if (r.error() != null) errores.add(r.error());
        }

        log.info("Consumo de la cola 1: {} leidos, {} guardados en Oracle, {} enviados a la cola 2",
                leidos, guardados.size(), errores.size());
        return new ResultadoConsumo(leidos, guardados.size(), errores.size(), guardados, errores);
    }

    private TicketProcesado procesar(byte[] body) {
        TicketMensaje m = TicketProductor.leer(body);

        if (m.simularError()) {
            throw new IllegalStateException("error simulado al procesar el ticket " + m.ticketId());
        }
        if ((m.ticketId() == null && m.compraId() == null) || m.evento() == null || m.evento().isBlank()) {
            throw new IllegalArgumentException("mensaje incompleto (sin ticketId/compraId o evento)");
        }

        TicketProcesado tp = new TicketProcesado();
        tp.setMessageId(m.messageId());
        tp.setOperacion(m.operacion());
        tp.setTicketId(m.ticketId());
        tp.setEvento(m.evento());
        tp.setUsuario(m.usuario());
        tp.setPrecio(m.precio());
        tp.setEstado(m.estado());
        tp.setAsiento(m.asiento());
        tp.setS3Key(m.s3Key());
        tp.setFechaMensaje(m.fecha());
        tp.setCompraId(m.compraId());
        tp.setCantidad(m.cantidad());
        tp.setTotal(m.total());
        TicketProcesado guardado = repo.save(tp);   // INSERT en Oracle Cloud

        if (m.compraId() != null) {
            actualizarCompra(m.compraId(), EstadoCompra.CONFIRMADA);
        }
        return guardado;
    }

    private void marcarCompraRechazada(byte[] body) {
        try {
            TicketMensaje m = TicketProductor.leer(body);
            if (m.compraId() != null) {
                actualizarCompra(m.compraId(), EstadoCompra.RECHAZADA);
            }
        } catch (Exception e) {
            log.warn("No se pudo marcar la compra como rechazada: {}", e.getMessage());
        }
    }

    private void actualizarCompra(Long compraId, EstadoCompra estado) {
        compraRepo.findById(compraId).ifPresent(c -> {
            c.setEstado(estado);
            compraRepo.save(c);
        });
    }

    public List<TicketProcesado> listarProcesados() {
        return repo.findAllByOrderByIdDesc();
    }

    public EstadoColas estado() {
        return new EstadoColas(cola1, contar(cola1), cola2, contar(cola2));
    }

    private long contar(String cola) {
        QueueInformation info = amqpAdmin.getQueueInfo(cola);
        return info == null ? 0 : info.getMessageCount();
    }
}
