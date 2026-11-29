package br.com.onepiecemarket.auth;

import br.com.onepiecemarket.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "email_action_tokens", schema = "onepiece_market")
public class EmailActionToken {

    public enum Action { VERIFY_EMAIL, RESET_PASSWORD }

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false, length = 24)
    @Enumerated(EnumType.STRING)
    private Action action;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected EmailActionToken() {
    }

    public EmailActionToken(User user, String tokenHash, Action action, Instant expiresAt) {
        this.id = UUID.randomUUID();
        this.user = user;
        this.tokenHash = tokenHash;
        this.action = action;
        this.expiresAt = expiresAt;
    }

    public void markUsed() { this.usedAt = Instant.now(); }
    public User getUser() { return user; }
    public Action getAction() { return action; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getUsedAt() { return usedAt; }

    @PrePersist
    void onCreate() { createdAt = Instant.now(); }
}
