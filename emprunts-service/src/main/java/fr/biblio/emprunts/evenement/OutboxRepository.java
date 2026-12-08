package fr.biblio.emprunts.evenement;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.QueryHints;

import java.util.List;

public interface OutboxRepository extends JpaRepository<OutboxEvenement, Long> {

    /**
     * Événements à publier, verrouillés pour la transaction du relais. Délai -2 = SKIP LOCKED :
     * si plusieurs instances d'emprunts tournent, chacune prend des lignes différentes,
     * un même événement n'est donc jamais publié deux fois en parallèle.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    List<OutboxEvenement> findTop50ByPublieLeIsNullOrderByIdAsc();
}
