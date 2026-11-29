package br.com.onepiecemarket.order;

import br.com.onepiecemarket.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "order_status_history", schema = "onepiece_market")
public class OrderStatusHistory {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_order_id")
    private SellerOrder sellerOrder;

    @Column(name = "old_status", length = 24)
    private String oldStatus;

    @Column(name = "new_status", nullable = false, length = 24)
    private String newStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "changed_by")
    private User changedBy;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, String> details;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected OrderStatusHistory() {
    }

    public OrderStatusHistory(Order order, OrderStatus oldStatus, OrderStatus newStatus, User changedBy) {
        this.id = UUID.randomUUID();
        this.order = order;
        this.oldStatus = oldStatus == null ? null : oldStatus.name();
        this.newStatus = newStatus.name();
        this.changedBy = changedBy;
    }

    public OrderStatusHistory(
            SellerOrder sellerOrder, OrderStatus oldStatus, OrderStatus newStatus, User changedBy) {
        this.id = UUID.randomUUID();
        this.sellerOrder = sellerOrder;
        this.oldStatus = oldStatus == null ? null : oldStatus.name();
        this.newStatus = newStatus.name();
        this.changedBy = changedBy;
    }
}
