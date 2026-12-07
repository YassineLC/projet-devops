package fr.biblio.statistiques.evenement;

import fr.biblio.statistiques.projection.ProjectionEmprunts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Consomme les événements d'emprunt. L'acquittement n'a lieu qu'après la transaction locale :
 * en cas d'erreur, 3 tentatives (backoff) puis rejet vers la file d'erreur (DLQ).
 */
@Component
public class ConsommateurEmprunts {

    private static final Logger log = LoggerFactory.getLogger(ConsommateurEmprunts.class);

    private final ProjectionEmprunts projection;

    public ConsommateurEmprunts(ProjectionEmprunts projection) {
        this.projection = projection;
    }

    @RabbitListener(queues = TopologieRabbit.QUEUE)
    public void recevoir(Message message) {
        String corps = new String(message.getBody(), StandardCharsets.UTF_8);
        boolean applique = projection.appliquer(corps);
        log.info("Événement {} ({}) {}", message.getMessageProperties().getType(),
                message.getMessageProperties().getMessageId(), applique ? "appliqué" : "déjà traité, ignoré");
    }
}
