package br.com.onepiecemarket.review;

import br.com.onepiecemarket.order.SellerOrder;
import br.com.onepiecemarket.store.Store;
import br.com.onepiecemarket.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reviews", schema = "onepiece_market")
public class Review {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_order_id", nullable = false)
    private SellerOrder sellerOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "buyer_id", nullable = false)
    private User buyer;

    @Column(nullable = false)
    private int rating;

    @Column(length = 2000)
    private String comment;

    @Column(nullable = false, length = 20)
    private String status = "PUBLISHED";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "moderated_by")
    private User moderatedBy;

    @Column(name = "moderated_at")
    private Instant moderatedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Review() {
    }

    public Review(SellerOrder sellerOrder, Store store, User buyer, int rating, String comment) {
        this.id = UUID.randomUUID();
        this.sellerOrder = sellerOrder;
        this.store = store;
        this.buyer = buyer;
        this.rating = rating;
        this.comment = comment;
    }

    public void moderate(String status, User moderator) {
        this.status = status;
        this.moderatedBy = moderator;
        this.moderatedAt = Instant.now();
    }

    @PrePersist
    void onCreate() { createdAt = Instant.now(); }

    public UUID getId() { return id; }
    public Store getStore() { return store; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
