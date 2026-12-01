package fr.biblio.statistiques.projection;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(ProjectionEmprunts.class)
class ProjectionEmpruntsTest {

    @Autowired
    ProjectionEmprunts projection;

    @Autowired
    EmpruntVueRepository vues;

    @Autowired
    EvenementTraiteRepository traites;

    @BeforeEach
    void setUp() {
        vues.deleteAll();
        traites.deleteAll();
    }

    static String enregistre(String eventId, long empruntId, long livreId, String retourPrevu) {
        return """
                {"eventType": "EmpruntEnregistre", "eventVersion": 1, "eventId": "%s",
                 "occurredAt": "2026-12-01T10:00:00Z", "empruntId": %d, "livreId": %d,
                 "titreLivre": "Dune", "auteurs": "Frank Herbert",
                 "couvertureUrl": "https://covers.openlibrary.org/b/id/1-L.jpg",
                 "dateEmprunt": "2026-12-01", "dateRetourPrevue": "%s"}
                """.formatted(eventId, empruntId, livreId, retourPrevu);
    }

    static String rendu(String eventId, long empruntId, long livreId) {
        return """
                {"eventType": "EmpruntRendu", "eventVersion": 1, "eventId": "%s",
                 "occurredAt": "2026-12-05T10:00:00Z", "empruntId": %d, "livreId": %d, "dateRetour": "2026-12-05"}
                """.formatted(eventId, empruntId, livreId);
    }

    @Test
    void empruntEnregistre_creeLaVueLocale() {
        boolean applique = projection.appliquer(enregistre(UUID.randomUUID().toString(), 42, 7, "2026-12-15"));

        assertThat(applique).isTrue();
        EmpruntVue vue = vues.findById(42L).orElseThrow();
        assertThat(vue.getLivreId()).isEqualTo(7);
        assertThat(vue.getTitre()).isEqualTo("Dune");
        assertThat(vue.getDateRetourPrevue()).isEqualTo(LocalDate.parse("2026-12-15"));
        assertThat(vue.getDateRetour()).isNull();
    }

    @Test
    void memeEvenementRecuDeuxFois_unSeulEffet() {
        String evenement = enregistre("6f1c2b9e-3d4a-4b8e-9c71-2a5d8e0f4b13", 42, 7, "2026-12-15");

        assertThat(projection.appliquer(evenement)).isTrue();
        assertThat(projection.appliquer(evenement)).as("doublon ignoré").isFalse();

        assertThat(vues.count()).isEqualTo(1);
        assertThat(traites.count()).isEqualTo(1);
    }

    @Test
    void renduRecuAvantEnregistre_vueFinaleComplete() {
        projection.appliquer(rendu(UUID.randomUUID().toString(), 42, 7));
        projection.appliquer(enregistre(UUID.randomUUID().toString(), 42, 7, "2026-12-15"));

        EmpruntVue vue = vues.findById(42L).orElseThrow();
        assertThat(vue.getTitre()).isEqualTo("Dune");
        assertThat(vue.getDateRetour()).isEqualTo(LocalDate.parse("2026-12-05"));
        assertThat(vue.isEnregistre()).isTrue();
    }

    @Test
    void evenementSansIdentifiant_refuse() {
        assertThatThrownBy(() -> projection.appliquer("{\"eventType\": \"EmpruntEnregistre\", \"eventVersion\": 1}"))
                .isInstanceOf(EvenementInvalideException.class);
    }

    @Test
    void versionNonSupportee_refusee() {
        String v2 = enregistre(UUID.randomUUID().toString(), 42, 7, "2026-12-15").replace("\"eventVersion\": 1", "\"eventVersion\": 2");

        assertThatThrownBy(() -> projection.appliquer(v2)).isInstanceOf(EvenementInvalideException.class);
    }

    @Test
    void jsonIllisible_refuse() {
        assertThatThrownBy(() -> projection.appliquer("pas du json")).isInstanceOf(EvenementInvalideException.class);
    }
}
