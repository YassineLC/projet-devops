package fr.biblio.emprunts.evenement;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

/**
 * Publie les événements de l'outbox dans l'ordre d'écriture. Un événement n'est marqué publié
 * qu'après confirmation du broker ; en cas d'échec on s'arrête pour préserver l'ordre et on
 * réessaie au passage suivant (livraison au moins une fois, les consommateurs sont idempotents).
 */
public class RelaisOutbox {

    private static final Logger log = LoggerFactory.getLogger(RelaisOutbox.class);

    private final OutboxRepository outbox;
    private final ExpediteurEvenements expediteur;

    public RelaisOutbox(OutboxRepository outbox, ExpediteurEvenements expediteur) {
        this.outbox = outbox;
        this.expediteur = expediteur;
    }

    @Transactional
    public int relayer() {
        int publies = 0;
        for (OutboxEvenement evenement : outbox.findTop50ByPublieLeIsNullOrderByIdAsc()) {
            try {
                expediteur.envoyer(evenement);
            } catch (RuntimeException e) {
                evenement.echec(e.getMessage());
                outbox.save(evenement);
                log.warn("Publication de {} ({}) impossible, nouvel essai plus tard : {}",
                        evenement.getEventType(), evenement.getEventId(), e.getMessage());
                break;
            }
            evenement.marquerPublie();
            outbox.save(evenement);
            publies++;
        }
        return publies;
    }
}
