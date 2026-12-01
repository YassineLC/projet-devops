package fr.biblio.statistiques.projection;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EvenementTraiteRepository extends JpaRepository<EvenementTraite, Long> {

    boolean existsByEventIdAndConsommateur(String eventId, String consommateur);
}
