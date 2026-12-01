package fr.biblio.emprunts.evenement;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
public class EvenementsConfig {

    /** Point d'entrée unique des événements de la bibliothèque (déclaré durable, idempotent). */
    @Bean
    TopicExchange exchangeEvenements(@Value("${evenements.exchange}") String nom) {
        return new TopicExchange(nom, true, false);
    }

    @Bean
    ExpediteurEvenements expediteurEvenements(RabbitTemplate rabbit, @Value("${evenements.exchange}") String exchange) {
        return new RabbitExpediteur(rabbit, exchange);
    }

    @Bean
    RelaisOutbox relaisOutbox(OutboxRepository outbox, ExpediteurEvenements expediteur) {
        return new RelaisOutbox(outbox, expediteur);
    }

    /** Relais périodique, désactivable (tests, ou instance sans broker). */
    @Configuration
    @EnableScheduling
    @ConditionalOnProperty(name = "evenements.relais.actif", havingValue = "true", matchIfMissing = true)
    static class Planification {

        private final RelaisOutbox relais;

        Planification(RelaisOutbox relais) {
            this.relais = relais;
        }

        @Scheduled(fixedDelayString = "${evenements.relais.intervalle-ms:1000}")
        void relayer() {
            relais.relayer();
        }
    }
}
