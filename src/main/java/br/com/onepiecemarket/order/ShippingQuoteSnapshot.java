package br.com.onepiecemarket.order;

import br.com.onepiecemarket.shipping.ShippingQuoteProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "shipping_quote_snapshots", schema = "onepiece_market")
public class ShippingQuoteSnapshot {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_order_id", nullable = false)
    private SellerOrder sellerOrder;

    @Column(nullable = false, length = 60)
    private String provider;

    @Column(name = "service_code", nullable = false, length = 120)
    private String serviceCode;

    @Column(name = "service_name", nullable = false, length = 200)
    private String serviceName;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "estimated_delivery_days")
    private Integer estimatedDeliveryDays;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected ShippingQuoteSnapshot() {
    }

    public ShippingQuoteSnapshot(SellerOrder sellerOrder, ShippingQuoteProvider.ShippingQuote quote) {
        this.id = UUID.randomUUID();
        this.sellerOrder = sellerOrder;
        this.provider = quote.provider();
        this.serviceCode = quote.serviceCode();
        this.serviceName = quote.serviceName();
        this.amount = quote.amount();
        this.currency = quote.currency();
        this.estimatedDeliveryDays = quote.estimatedDeliveryDays();
        this.expiresAt = quote.expiresAt();
    }

    public String getProvider() { return provider; }
    public String getServiceCode() { return serviceCode; }
    public String getServiceName() { return serviceName; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public Integer getEstimatedDeliveryDays() { return estimatedDeliveryDays; }
    public Instant getExpiresAt() { return expiresAt; }
}
