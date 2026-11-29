package br.com.onepiecemarket.order;

import br.com.onepiecemarket.store.Store;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "seller_orders", schema = "onepiece_market")
public class SellerOrder {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private OrderStatus status;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "items_subtotal", nullable = false, precision = 14, scale = 2)
    private BigDecimal itemsSubtotal;

    @Column(name = "shipping_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal shippingAmount;

    @Column(name = "commission_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal commissionAmount;

    @Column(name = "seller_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal sellerAmount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SellerOrder() {
    }

    public SellerOrder(
            Order order,
            Store store,
            BigDecimal itemsSubtotal,
            BigDecimal shippingAmount,
            BigDecimal commissionAmount) {
        this.id = UUID.randomUUID();
        this.order = order;
        this.store = store;
        this.status = OrderStatus.PENDING_PAYMENT;
        this.currency = order.getCurrency();
        this.itemsSubtotal = itemsSubtotal;
        this.shippingAmount = shippingAmount;
        this.commissionAmount = commissionAmount;
        this.sellerAmount = itemsSubtotal.add(shippingAmount).subtract(commissionAmount);
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Order getOrder() { return order; }
    public Store getStore() { return store; }
    public OrderStatus getStatus() { return status; }
    public String getCurrency() { return currency; }
    public BigDecimal getItemsSubtotal() { return itemsSubtotal; }
    public BigDecimal getShippingAmount() { return shippingAmount; }
    public BigDecimal getCommissionAmount() { return commissionAmount; }
    public BigDecimal getSellerAmount() { return sellerAmount; }

    public void changeStatus(OrderStatus status) {
        this.status = status;
    }
}
