package fr.biblio.emprunts.evenement;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.nio.charset.StandardCharsets;

/** Envoi persistant sur l'exchange topic, avec attente de la confirmation du broker (publisher confirms). */
public class RabbitExpediteur implements ExpediteurEvenements {

    static final long DELAI_CONFIRMATION_MS = 5000;

    private final RabbitTemplate rabbit;
    private final String exchange;

    public RabbitExpediteur(RabbitTemplate rabbit, String exchange) {
        this.rabbit = rabbit;
        this.exchange = exchange;
    }

    @Override
    public void envoyer(OutboxEvenement evenement) {
        Message message = MessageBuilder.withBody(evenement.getPayload().getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setContentEncoding(StandardCharsets.UTF_8.name())
                .setMessageId(evenement.getEventId())
                .setType(evenement.getEventType())
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .build();
        rabbit.invoke(operations -> {
            operations.send(exchange, evenement.getRoutingKey(), message);
            operations.waitForConfirmsOrDie(DELAI_CONFIRMATION_MS);
            return null;
        });
    }
}
