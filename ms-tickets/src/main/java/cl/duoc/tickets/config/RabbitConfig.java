package cl.duoc.tickets.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuracion de las colas en RabbitMQ.
 *
 *  Cola 1 (tickets.cola1): recibe todos los mensajes de tickets.
 *  Cola 2 (tickets.cola2.errores): guarda los mensajes con error.
 *
 *  La cola 1 tiene configurado un "dead letter exchange": todo mensaje que el
 *  consumidor rechace en la cola 1 se envia automaticamente a la cola 2.
 *  El productor tambien envia directamente a la cola 2 cuando no puede publicar en la cola 1.
 */
@Configuration
public class RabbitConfig {

    private static final Logger log = LoggerFactory.getLogger(RabbitConfig.class);

    @Value("${app.rabbit.exchange}")            private String exchange;
    @Value("${app.rabbit.cola1}")               private String cola1;
    @Value("${app.rabbit.routing-key}")         private String routingKey;
    @Value("${app.rabbit.exchange-errores}")    private String exchangeErrores;
    @Value("${app.rabbit.cola2}")               private String cola2;
    @Value("${app.rabbit.routing-key-errores}") private String routingKeyErrores;

    @Bean
    public DirectExchange ticketsExchange() {
        return new DirectExchange(exchange, true, false);
    }

    @Bean
    public DirectExchange erroresExchange() {
        return new DirectExchange(exchangeErrores, true, false);
    }

    @Bean
    public Queue cola1() {
        return QueueBuilder.durable(cola1)
                .deadLetterExchange(exchangeErrores)
                .deadLetterRoutingKey(routingKeyErrores)
                .build();
    }

    @Bean
    public Queue cola2() {
        return QueueBuilder.durable(cola2).build();
    }

    @Bean
    public Binding bindingCola1(Queue cola1, DirectExchange ticketsExchange) {
        return BindingBuilder.bind(cola1).to(ticketsExchange).with(routingKey);
    }

    @Bean
    public Binding bindingCola2(Queue cola2, DirectExchange erroresExchange) {
        return BindingBuilder.bind(cola2).to(erroresExchange).with(routingKeyErrores);
    }

    /** Crea las colas en RabbitMQ apenas arranca la aplicacion (asi se ven en el panel). */
    @Bean
    public ApplicationRunner declararColas(AmqpAdmin amqpAdmin) {
        return args -> {
            try {
                if (amqpAdmin instanceof RabbitAdmin admin) {
                    admin.initialize();
                }
                log.info("Colas declaradas en RabbitMQ: {} y {}", cola1, cola2);
            } catch (Exception e) {
                log.warn("RabbitMQ no disponible al iniciar; las colas se crearan al primer uso: {}", e.getMessage());
            }
        };
    }
}
