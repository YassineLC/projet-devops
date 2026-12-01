package fr.biblio.statistiques.api;

import fr.biblio.statistiques.projection.EmpruntVue;
import fr.biblio.statistiques.projection.EmpruntVueRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.rabbitmq.listener.simple.auto-startup=false")
@AutoConfigureMockMvc
class StatistiquesControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    EmpruntVueRepository vues;

    @BeforeEach
    void setUp() {
        vues.deleteAll();
        LocalDate aujourdhui = LocalDate.now();
        // Dune : 3 emprunts dont 1 en cours en retard ; Fondation : 1 emprunt rendu
        vues.save(EmpruntVue.enregistre(1, 7, "Dune", "Frank Herbert", "c1", aujourdhui.minusDays(20), aujourdhui.minusDays(6)));
        vues.save(EmpruntVue.enregistre(2, 7, "Dune", "Frank Herbert", "c1", aujourdhui.minusDays(3), aujourdhui.plusDays(11)));
        EmpruntVue rendu = EmpruntVue.enregistre(3, 7, "Dune", "Frank Herbert", "c1", aujourdhui.minusDays(30), aujourdhui.minusDays(16));
        rendu.rendre(aujourdhui.minusDays(17));
        vues.save(rendu);
        EmpruntVue fondation = EmpruntVue.enregistre(4, 9, "Fondation", "Isaac Asimov", "c2",
                aujourdhui.minusDays(5), aujourdhui.plusDays(9));
        fondation.rendre(aujourdhui.minusDays(1));
        vues.save(fondation);
    }

    @Test
    void statistiques_agregeesDepuisLaVueLocale() throws Exception {
        mockMvc.perform(get("/api/statistiques"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEmprunts").value(4))
                .andExpect(jsonPath("$.enCours").value(2))
                .andExpect(jsonPath("$.enRetard").value(1))
                .andExpect(jsonPath("$.livresPopulaires[0].titre").value("Dune"))
                .andExpect(jsonPath("$.livresPopulaires[0].nbEmprunts").value(3))
                .andExpect(jsonPath("$.livresPopulaires[1].titre").value("Fondation"))
                .andExpect(jsonPath("$.livresPopulaires[1].couvertureUrl").value("c2"));
    }

    @Test
    void statistiques_vueVide() throws Exception {
        vues.deleteAll();

        mockMvc.perform(get("/api/statistiques"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEmprunts").value(0))
                .andExpect(jsonPath("$.livresPopulaires.length()").value(0));
    }
}
