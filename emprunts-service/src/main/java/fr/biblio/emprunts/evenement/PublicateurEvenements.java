package fr.biblio.emprunts.evenement;

import fr.biblio.emprunts.catalogue.DetailsLivre;
import fr.biblio.emprunts.emprunt.Emprunt;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Écrit les événements d'intégration dans l'outbox, dans la transaction de l'emprunt
 * (contrats : contracts/events/emprunt-enregistre/v1 et emprunt-rendu/v1).
 */
@Service
public class PublicateurEvenements {

    static final String ENREGISTRE = "EmpruntEnregistre";
    static final String RENDU = "EmpruntRendu";

    private final OutboxRepository outbox;
    private final JsonMapper json = JsonMapper.builder().build();

    public PublicateurEvenements(OutboxRepository outbox) {
        this.outbox = outbox;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void empruntEnregistre(Emprunt emprunt, DetailsLivre livre) {
        Map<String, Object> corps = entete(ENREGISTRE);
        corps.put("empruntId", emprunt.getId());
        corps.put("livreId", emprunt.getLivreId());
        corps.put("titreLivre", emprunt.getTitreLivre());
        corps.put("auteurs", livre.auteurs());
        corps.put("couvertureUrl", livre.couvertureUrl());
        corps.put("dateEmprunt", emprunt.getDateEmprunt().toString());
        corps.put("dateRetourPrevue", emprunt.getDateRetourPrevue().toString());
        enregistrer(corps, emprunt, "emprunt.enregistre.v1");
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void empruntRendu(Emprunt emprunt) {
        Map<String, Object> corps = entete(RENDU);
        corps.put("empruntId", emprunt.getId());
        corps.put("livreId", emprunt.getLivreId());
        corps.put("dateRetour", emprunt.getDateRetour().toString());
        enregistrer(corps, emprunt, "emprunt.rendu.v1");
    }

    private Map<String, Object> entete(String type) {
        Map<String, Object> corps = new LinkedHashMap<>();
        corps.put("eventType", type);
        corps.put("eventVersion", 1);
        corps.put("eventId", UUID.randomUUID().toString());
        corps.put("occurredAt", Instant.now().toString());
        return corps;
    }

    private void enregistrer(Map<String, Object> corps, Emprunt emprunt, String routingKey) {
        outbox.save(new OutboxEvenement((String) corps.get("eventId"), (String) corps.get("eventType"), 1,
                String.valueOf(emprunt.getId()), routingKey, json.writeValueAsString(corps),
                MDC.get(FiltreCorrelation.CLE_MDC)));
    }
}
