package fr.biblio.statistiques.projection;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Compatibilité consommateur : les exemples officiels du dossier contracts/ (partagé avec le
 * producteur) doivent être acceptés ; une version non supportée doit être refusée explicitement.
 */
@DataJpaTest
@Import(ProjectionEmprunts.class)
class ContratsEvenementsTest {

    private static final Path CONTRATS = Path.of("..", "contracts", "events");

    @Autowired
    ProjectionEmprunts projection;

    @Autowired
    EmpruntVueRepository vues;

    @BeforeEach
    void setUp() {
        vues.deleteAll();
    }

    private static String exemple(String evenement) throws IOException {
        return Files.readString(CONTRATS.resolve(evenement + "/v1/examples/" + evenement + ".json"));
    }

    @Test
    void exemplesV1_acceptes() throws IOException {
        assertThat(projection.appliquer(exemple("emprunt-enregistre"))).isTrue();
        assertThat(projection.appliquer(exemple("emprunt-rendu"))).isTrue();

        EmpruntVue vue = vues.findById(42L).orElseThrow();
        assertThat(vue.getTitre()).isEqualTo("Dune");
        assertThat(vue.getDateRetour()).isNotNull();
    }

    @Test
    void versionV2_refuseeExplicitement() throws IOException {
        String v2 = exemple("emprunt-enregistre").replace("\"eventVersion\": 1", "\"eventVersion\": 2");

        assertThatThrownBy(() -> projection.appliquer(v2))
                .isInstanceOf(EvenementInvalideException.class)
                .hasMessageContaining("Version non supportée");
    }
}
