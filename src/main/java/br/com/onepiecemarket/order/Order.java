package br.com.onepiecemarket.order;

import br.com.onepiecemarket.user.Address;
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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(
        name = "orders",
        schema = "onepiece_market",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_orders_buyer_idempotency",
                columnNames = {"buyer_id", "idempotency_key"}))
public class Order {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "buyer_id", nullable = false)
    private User buyer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shipping_address_id", nullable = false)
    private Address shippingAddress;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "shipping_address_snapshot", nullable = false, columnDefinition = "jsonb")
    private Map<String, String> shippingAddressSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private OrderStatus status;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "items_subtotal", nullable = false, precision = 14, scale = 2)
    private BigDecimal itemsSubtotal;

    @Column(name = "shipping_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal shippingTotal;

    @Column(name = "grand_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal grandTotal;

    @Column(name = "idempotency_key", nullable = false, length = 160)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Order() {
    }

    public Order(
            User buyer,
            Address shippingAddress,
            Map<String, String> shippingAddressSnapshot,
            BigDecimal itemsSubtotal,
            BigDecimal shippingTotal,
            String idempotencyKey) {
        this.id = UUID.randomUUID();
        this.buyer = buyer;
        this.shippingAddress = shippingAddress;
        this.shippingAddressSnapshot = Map.copyOf(shippingAddressSnapshot);
        this.status = OrderStatus.PENDING_PAYMENT;
        this.currency = "BRL";
        this.itemsSubtotal = itemsSubtotal;
        this.shippingTotal = shippingTotal;
        this.grandTotal = itemsSubtotal.add(shippingTotal);
        this.idempotencyKey = idempotencyKey;
    }

    public void changeStatus(OrderStatus status) {
        this.status = status;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getBuyerId() { return buyer.getId(); }
    public OrderStatus getStatus() { return status; }
    public String getCurrency() { return currency; }
    public BigDecimal getItemsSubtotal() { return itemsSubtotal; }
    public BigDecimal getShippingTotal() { return shippingTotal; }
    public BigDecimal getGrandTotal() { return grandTotal; }
    public Instant getCreatedAt() { return createdAt; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Map<String, String> getShippingAddressSnapshot() { return shippingAddressSnapshot; }
}
