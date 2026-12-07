package fr.biblio.statistiques.projection;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/**
 * Événements déjà appliqués : (eventId, consommateur) unique, enregistré dans la même transaction
 * que la projection. Une redélivrance du broker ne produit donc qu'un seul effet métier.
 */
@Entity
@Table(name = "processed_events",
        uniqueConstraints = @UniqueConstraint(name = "uc_event_consumer", columnNames = {"event_id", "consumer_name"}))
public class EvenementTraite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 36)
    private String eventId;

    @Column(name = "consumer_name", nullable = false, length = 100)
    private String consommateur;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(name = "processed_at", nullable = false)
    private Instant traiteLe;

    protected EvenementTraite() {
    }

    EvenementTraite(String eventId, String consommateur, String eventType) {
        this.eventId = eventId;
        this.consommateur = consommateur;
        this.eventType = eventType;
        this.traiteLe = Instant.now();
    }

    public String getEventId() { return eventId; }
    public String getEventType() { return eventType; }
}
