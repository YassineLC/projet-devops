package fr.biblio.emprunts.evenement;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Événement d'intégration en attente de publication (pattern transactional outbox). */
@Entity
@Table(name = "outbox")
public class OutboxEvenement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 36)
    private String eventId;

    @Column(nullable = false)
    private String eventType;

    private Integer eventVersion;

    /** Identifiant de l'emprunt concerné (agrégat). */
    private String aggregateId;

    /** Corrélation de la requête HTTP d'origine, propagée jusqu'au consommateur. */
    @Column(length = 100)
    private String correlationId;

    @Column(nullable = false)
    private String routingKey;

    @Column(nullable = false, length = 4000)
    private String payload;

    @Column(nullable = false)
    private Instant creeLe;

    private Instant publieLe;

    private int tentatives;

    @Column(length = 1000)
    private String derniereErreur;

    protected OutboxEvenement() {
    }

    public OutboxEvenement(String eventType, String routingKey, String payload) {
        this(UUID.randomUUID().toString(), eventType, 1, null, routingKey, payload, null);
    }

    public OutboxEvenement(String eventId, String eventType, int eventVersion, String aggregateId,
                           String routingKey, String payload, String correlationId) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.eventVersion = eventVersion;
        this.aggregateId = aggregateId;
        this.routingKey = routingKey;
        this.payload = payload;
        this.correlationId = correlationId;
        this.creeLe = Instant.now();
    }

    void marquerPublie() {
        this.publieLe = Instant.now();
    }

    void echec(String erreur) {
        this.tentatives++;
        this.derniereErreur = erreur == null ? null : erreur.substring(0, Math.min(erreur.length(), 1000));
    }

    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public String getEventType() { return eventType; }
    public String getRoutingKey() { return routingKey; }
    public String getPayload() { return payload; }
    public Instant getCreeLe() { return creeLe; }
    public Instant getPublieLe() { return publieLe; }
    public int getTentatives() { return tentatives; }
    public Integer getEventVersion() { return eventVersion; }
    public String getAggregateId() { return aggregateId; }
    public String getCorrelationId() { return correlationId; }
    public String getDerniereErreur() { return derniereErreur; }
}
