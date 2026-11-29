package br.com.onepiecemarket.payment;

import br.com.onepiecemarket.order.Order;
import br.com.onepiecemarket.order.SellerOrder;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payments", schema = "onepiece_market")
public class Payment {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_order_id")
    private SellerOrder sellerOrder;

    @Column(nullable = false, length = 60)
    private String provider;

    @Column(name = "provider_payment_id", length = 200)
    private String providerPaymentId;

    @Column(name = "provider_checkout_id", length = 200)
    private String providerCheckoutId;

    @Column(name = "checkout_url", length = 1000)
    private String checkoutUrl;

    @Column(nullable = false, length = 24)
    private String status;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 160)
    private String idempotencyKey;

    @Column(name = "client_idempotency_key", nullable = false, length = 160)
    private String clientIdempotencyKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Payment() {
    }

    public Payment(
            UUID paymentId,
            SellerOrder sellerOrder,
            String provider,
            PaymentGateway.PaymentSession session,
            String idempotencyKey,
            String clientIdempotencyKey) {
        this.id = paymentId;
        this.order = sellerOrder.getOrder();
        this.sellerOrder = sellerOrder;
        this.provider = provider;
        this.providerCheckoutId = session.providerCheckoutId();
        this.checkoutUrl = session.checkoutUrl();
        this.status = "PENDING";
        this.amount = sellerOrder.getItemsSubtotal().add(sellerOrder.getShippingAmount());
        this.currency = sellerOrder.getOrder().getCurrency();
        this.idempotencyKey = idempotencyKey;
        this.clientIdempotencyKey = clientIdempotencyKey;
    }

    public void changeStatus(String status) {
        this.status = status;
    }

    public void setProviderPaymentId(String providerPaymentId) {
        this.providerPaymentId = providerPaymentId;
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
    public Order getOrder() { return order; }
    public SellerOrder getSellerOrder() { return sellerOrder; }
    public String getProvider() { return provider; }
    public String getProviderPaymentId() { return providerPaymentId; }
    public String getProviderCheckoutId() { return providerCheckoutId; }
    public String getCheckoutUrl() { return checkoutUrl; }
    public String getStatus() { return status; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getClientIdempotencyKey() { return clientIdempotencyKey; }
}
