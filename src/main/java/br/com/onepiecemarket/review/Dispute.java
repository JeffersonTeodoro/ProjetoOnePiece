package br.com.onepiecemarket.review;

import br.com.onepiecemarket.order.SellerOrder;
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
@Table(name = "disputes", schema = "onepiece_market")
public class Dispute {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_order_id", nullable = false)
    private SellerOrder sellerOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "opened_by", nullable = false)
    private User openedBy;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Column(nullable = false, length = 24)
    private String status = "OPEN";

    @Column(length = 2000)
    private String resolution;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by")
    private User resolvedBy;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Dispute() {
    }

    public Dispute(SellerOrder sellerOrder, User openedBy, String reason) {
        this.id = UUID.randomUUID();
        this.sellerOrder = sellerOrder;
        this.openedBy = openedBy;
        this.reason = reason;
    }

    public void resolve(String status, String resolution, User moderator) {
        this.status = status;
        this.resolution = resolution;
        this.resolvedBy = moderator;
        this.resolvedAt = Instant.now();
    }

    public String getStatus() { return status; }

    @PrePersist
    void onCreate() { createdAt = Instant.now(); }
}
