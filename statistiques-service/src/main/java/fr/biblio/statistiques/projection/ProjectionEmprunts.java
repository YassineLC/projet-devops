package fr.biblio.statistiques.projection;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;

/**
 * Applique les événements EmpruntEnregistre / EmpruntRendu v1 à la vue locale.
 * Idempotente (processed_events) et tolérante au désordre (EmpruntRendu avant EmpruntEnregistre).
 */
@Service
public class ProjectionEmprunts {

    static final String CONSOMMATEUR = "statistiques-service";

    private final EmpruntVueRepository vues;
    private final EvenementTraiteRepository traites;
    private final JsonMapper json = JsonMapper.builder().build();

    public ProjectionEmprunts(EmpruntVueRepository vues, EvenementTraiteRepository traites) {
        this.vues = vues;
        this.traites = traites;
    }

    /** @return faux si l'événement avait déjà été appliqué (doublon). */
    @Transactional
    public boolean appliquer(String message) {
        JsonNode evenement = lire(message);
        String eventId = texte(evenement, "eventId");
        String type = texte(evenement, "eventType");
        if (evenement.path("eventVersion").asInt(-1) != 1) {
            throw new EvenementInvalideException("Version non supportée pour " + type);
        }
        if (traites.existsByEventIdAndConsommateur(eventId, CONSOMMATEUR)) {
            return false;
        }
        switch (type) {
            case "EmpruntEnregistre" -> enregistre(evenement);
            case "EmpruntRendu" -> rendu(evenement);
            default -> throw new EvenementInvalideException("Type d'événement inconnu : " + type);
        }
        traites.save(new EvenementTraite(eventId, CONSOMMATEUR, type));
        return true;
    }

    private void enregistre(JsonNode e) {
        long empruntId = nombre(e, "empruntId");
        EmpruntVue vue = vues.findById(empruntId).orElseGet(() -> EmpruntVue.partielle(empruntId, nombre(e, "livreId")));
        vue.completer(texte(e, "titreLivre"), optionnel(e, "auteurs"), optionnel(e, "couvertureUrl"),
                date(e, "dateEmprunt"), date(e, "dateRetourPrevue"));
        vues.save(vue);
    }

    private void rendu(JsonNode e) {
        long empruntId = nombre(e, "empruntId");
        EmpruntVue vue = vues.findById(empruntId).orElseGet(() -> EmpruntVue.partielle(empruntId, nombre(e, "livreId")));
        vue.rendre(date(e, "dateRetour"));
        vues.save(vue);
    }

    private JsonNode lire(String message) {
        try {
            JsonNode noeud = json.readTree(message);
            if (noeud == null || !noeud.isObject()) {
                throw new EvenementInvalideException("Le message n'est pas un objet JSON");
            }
            return noeud;
        } catch (JacksonException e) {
            throw new EvenementInvalideException("JSON illisible : " + e.getOriginalMessage());
        }
    }

    private static String texte(JsonNode e, String champ) {
        JsonNode valeur = e.get(champ);
        if (valeur == null || !valeur.isString() || valeur.asString().isBlank()) {
            throw new EvenementInvalideException("Champ obligatoire manquant : " + champ);
        }
        return valeur.asString();
    }

    private static String optionnel(JsonNode e, String champ) {
        JsonNode valeur = e.get(champ);
        return valeur == null || valeur.isNull() ? null : valeur.asString();
    }

    private static long nombre(JsonNode e, String champ) {
        JsonNode valeur = e.get(champ);
        if (valeur == null || !valeur.canConvertToLong()) {
            throw new EvenementInvalideException("Champ numérique manquant : " + champ);
        }
        return valeur.asLong();
    }

    private static LocalDate date(JsonNode e, String champ) {
        try {
            return LocalDate.parse(texte(e, champ));
        } catch (java.time.format.DateTimeParseException ex) {
            throw new EvenementInvalideException("Date invalide : " + champ);
        }
    }
}
