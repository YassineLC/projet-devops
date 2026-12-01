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

    @Column(nullable = false)
    private String routingKey;

    @Column(nullable = false, length = 4000)
    private String payload;

    @Column(nullable = false)
    private Instant creeLe;

    private Instant publieLe;

    private int tentatives;

    protected OutboxEvenement() {
    }

    public OutboxEvenement(String eventType, String routingKey, String payload) {
        this(UUID.randomUUID().toString(), eventType, routingKey, payload);
    }

    public OutboxEvenement(String eventId, String eventType, String routingKey, String payload) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.routingKey = routingKey;
        this.payload = payload;
        this.creeLe = Instant.now();
    }

    void marquerPublie() {
        this.publieLe = Instant.now();
    }

    void echec() {
        this.tentatives++;
    }

    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public String getEventType() { return eventType; }
    public String getRoutingKey() { return routingKey; }
    public String getPayload() { return payload; }
    public Instant getCreeLe() { return creeLe; }
    public Instant getPublieLe() { return publieLe; }
    public int getTentatives() { return tentatives; }
}
