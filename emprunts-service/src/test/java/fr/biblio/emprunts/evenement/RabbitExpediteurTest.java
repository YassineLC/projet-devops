package fr.biblio.emprunts.evenement;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RabbitExpediteurTest {

    @Test
    void message_porteIdentiteTypeVersionEtCorrelation() {
        OutboxEvenement evenement = new OutboxEvenement("evt-1", "EmpruntEnregistre", 1, "42",
                "emprunt.enregistre.v1", "{\"a\":1}", "corr-123");
        RabbitExpediteur expediteur = new RabbitExpediteur(mock(RabbitTemplate.class), "bibliotheque.evenements");

        Message message = expediteur.construireMessage(evenement);

        MessageProperties p = message.getMessageProperties();
        assertThat(new String(message.getBody(), StandardCharsets.UTF_8)).isEqualTo("{\"a\":1}");
        assertThat(p.getMessageId()).isEqualTo("evt-1");
        assertThat(p.getType()).isEqualTo("EmpruntEnregistre");
        assertThat(p.getCorrelationId()).isEqualTo("corr-123");
        assertThat((Integer) p.getHeader("x-event-version")).isEqualTo(1);
        assertThat(p.getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
        assertThat(p.getContentType()).isEqualTo(MessageProperties.CONTENT_TYPE_JSON);
    }
}
