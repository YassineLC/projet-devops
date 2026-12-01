package fr.biblio.statistiques.api;

import fr.biblio.statistiques.projection.EmpruntVueRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** Lecture seule : les statistiques sont calculées sur la vue locale alimentée par les événements. */
@RestController
@RequestMapping("/api/statistiques")
public class StatistiquesController {

    private static final int TOP = 5;

    private final EmpruntVueRepository vues;

    public StatistiquesController(EmpruntVueRepository vues) {
        this.vues = vues;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public Statistiques statistiques() {
        return new Statistiques(
                vues.countByEnregistreTrue(),
                vues.countByEnregistreTrueAndDateRetourIsNull(),
                vues.countByEnregistreTrueAndDateRetourIsNullAndDateRetourPrevueBefore(LocalDate.now()),
                vues.livresPopulaires(PageRequest.of(0, TOP)));
    }
}
