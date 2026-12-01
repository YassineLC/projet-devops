package fr.biblio.emprunts.evenement;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OutboxRepository extends JpaRepository<OutboxEvenement, Long> {

    List<OutboxEvenement> findTop50ByPublieLeIsNullOrderByIdAsc();
}
