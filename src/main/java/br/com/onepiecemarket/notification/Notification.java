package br.com.onepiecemarket.notification;

import br.com.onepiecemarket.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "notifications", schema = "onepiece_market")
public class Notification {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 20)
    private String channel;

    @Column(name = "event_type", nullable = false, length = 120)
    private String eventType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, String> payload;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(nullable = false)
    private int attempts;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    protected Notification() {
    }

    public Notification(User user, String eventType, Map<String, String> payload) {
        this.id = UUID.randomUUID();
        this.user = user;
        this.channel = "EMAIL";
        this.eventType = eventType;
        this.payload = Map.copyOf(payload);
    }

    public void markSent() {
        this.status = "SENT";
        this.sentAt = Instant.now();
        this.attempts++;
    }

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public String getEventType() { return eventType; }
    public Map<String, String> getPayload() { return payload; }

    @PrePersist
    void onCreate() { createdAt = Instant.now(); }
}
