package fr.biblio.statistiques.evenement;

import fr.biblio.statistiques.projection.EvenementInvalideException;
import fr.biblio.statistiques.projection.ProjectionEmprunts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * Consomme les événements d'emprunt. L'acquittement n'a lieu qu'après la transaction locale.
 * <ul>
 *   <li>erreur définitive (contrat invalide, version non supportée) : envoi direct en DLQ avec le
 *   contexte de l'erreur, sans nouvelle tentative (rejouer ne changerait rien) ;</li>
 *   <li>erreur passagère (base indisponible…) : 3 tentatives avec backoff, puis DLQ par le broker.</li>
 * </ul>
 */
@Component
public class ConsommateurEmprunts {

    private static final Logger log = LoggerFactory.getLogger(ConsommateurEmprunts.class);
    static final String CONSOMMATEUR = "statistiques-service";

    private final ProjectionEmprunts projection;
    private final RabbitTemplate rabbit;

    public ConsommateurEmprunts(ProjectionEmprunts projection, RabbitTemplate rabbit) {
        this.projection = projection;
        this.rabbit = rabbit;
    }

    @RabbitListener(queues = TopologieRabbit.QUEUE)
    public void recevoir(Message message) {
        String correlation = message.getMessageProperties().getCorrelationId();
        MDC.put("correlationId", correlation == null ? "-" : correlation);
        try {
            String corps = new String(message.getBody(), StandardCharsets.UTF_8);
            boolean applique = projection.appliquer(corps);
            log.info("Événement {} ({}) {} [correlation={}]", message.getMessageProperties().getType(),
                    message.getMessageProperties().getMessageId(), applique ? "appliqué" : "déjà traité, ignoré", correlation);
        } catch (EvenementInvalideException e) {
            log.warn("Événement {} rejeté définitivement : {} [correlation={}]",
                    message.getMessageProperties().getMessageId(), e.getMessage(), correlation);
            rabbit.send(TopologieRabbit.DLX, TopologieRabbit.DLQ, versFileDErreur(message, e));
        } finally {
            MDC.remove("correlationId");
        }
    }

    private static Message versFileDErreur(Message message, EvenementInvalideException e) {
        return MessageBuilder.fromMessage(message)
                .setHeader("x-erreur-categorie", "definitive")
                .setHeader("x-erreur-message", e.getMessage())
                .setHeader("x-consommateur", CONSOMMATEUR)
                .setHeader("x-rejete-le", Instant.now().toString())
                .build();
    }
}
