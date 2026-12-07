package fr.biblio.statistiques.evenement;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topologie possédée par le consommateur : sa queue durable, ses abonnements et sa file d'erreur.
 * Le producteur (emprunts-service) ne connaît que l'exchange : ajouter un abonné ne le modifie pas.
 *
 * bibliotheque.evenements (topic) --emprunt.*.v1--> statistiques.emprunts
 *   en cas d'échec définitif : bibliotheque.dlx (direct) --> statistiques.emprunts.dlq
 */
@Configuration
public class TopologieRabbit {

    public static final String EXCHANGE = "bibliotheque.evenements";
    public static final String QUEUE = "statistiques.emprunts";
    public static final String DLX = "bibliotheque.dlx";
    public static final String DLQ = "statistiques.emprunts.dlq";

    @Bean
    TopicExchange exchangeEvenements() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    DirectExchange exchangeErreurs() {
        return new DirectExchange(DLX, true, false);
    }

    @Bean
    Queue queueStatistiques() {
        return QueueBuilder.durable(QUEUE)
                .deadLetterExchange(DLX)
                .deadLetterRoutingKey(DLQ)
                .build();
    }

    @Bean
    Queue fileErreurs() {
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    Binding abonnementEmprunts(Queue queueStatistiques, TopicExchange exchangeEvenements) {
        return BindingBuilder.bind(queueStatistiques).to(exchangeEvenements).with("emprunt.*.v1");
    }

    @Bean
    Binding abonnementErreurs(Queue fileErreurs, DirectExchange exchangeErreurs) {
        return BindingBuilder.bind(fileErreurs).to(exchangeErreurs).with(DLQ);
    }
}
