package br.com.onepiecemarket.store;

import br.com.onepiecemarket.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "store_members", schema = "onepiece_market")
public class StoreMembership {

    @EmbeddedId
    private StoreMembershipId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("storeId")
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("userId")
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StoreMemberRole role;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected StoreMembership() {
    }

    public StoreMembership(Store store, User user, StoreMemberRole role) {
        this.id = new StoreMembershipId(store.getId(), user.getId());
        this.store = store;
        this.user = user;
        this.role = role;
        this.createdAt = Instant.now();
    }

    public Store getStore() {
        return store;
    }

    public User getUser() {
        return user;
    }

    public StoreMemberRole getRole() {
        return role;
    }
}
