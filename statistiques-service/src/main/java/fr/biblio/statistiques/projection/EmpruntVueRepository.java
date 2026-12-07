package fr.biblio.statistiques.projection;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface EmpruntVueRepository extends JpaRepository<EmpruntVue, Long> {

    long countByEnregistreTrue();

    long countByEnregistreTrueAndDateRetourIsNull();

    long countByEnregistreTrueAndDateRetourIsNullAndDateRetourPrevueBefore(LocalDate date);

    @Query("""
            SELECT new fr.biblio.statistiques.projection.LivrePopulaire(
                v.livreId, MAX(v.titre), MAX(v.auteurs), MAX(v.couvertureUrl), COUNT(v))
            FROM EmpruntVue v
            WHERE v.enregistre = true
            GROUP BY v.livreId
            ORDER BY COUNT(v) DESC, MAX(v.titre) ASC
            """)
    List<LivrePopulaire> livresPopulaires(Pageable limite);
}
