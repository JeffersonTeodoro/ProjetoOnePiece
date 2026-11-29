package br.com.onepiecemarket.shipping;

import br.com.onepiecemarket.store.Store;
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
@Table(name = "store_shipping_rates", schema = "onepiece_market")
public class StoreShippingRate {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @Column(nullable = false, length = 120)
    private String label;

    @Column(name = "postal_code_start", nullable = false, length = 8)
    private String postalCodeStart;

    @Column(name = "postal_code_end", nullable = false, length = 8)
    private String postalCodeEnd;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "estimated_delivery_days")
    private Integer estimatedDeliveryDays;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected StoreShippingRate() {
    }

    public StoreShippingRate(
            Store store,
            String label,
            String postalCodeStart,
            String postalCodeEnd,
            BigDecimal amount,
            Integer estimatedDeliveryDays) {
        this.id = UUID.randomUUID();
        this.store = store;
        update(label, postalCodeStart, postalCodeEnd, amount, estimatedDeliveryDays);
    }

    public void update(
            String label,
            String postalCodeStart,
            String postalCodeEnd,
            BigDecimal amount,
            Integer estimatedDeliveryDays) {
        this.label = label;
        this.postalCodeStart = postalCodeStart;
        this.postalCodeEnd = postalCodeEnd;
        this.amount = amount;
        this.estimatedDeliveryDays = estimatedDeliveryDays;
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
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
    public Store getStore() { return store; }
    public String getLabel() { return label; }
    public String getPostalCodeStart() { return postalCodeStart; }
    public String getPostalCodeEnd() { return postalCodeEnd; }
    public BigDecimal getAmount() { return amount; }
    public Integer getEstimatedDeliveryDays() { return estimatedDeliveryDays; }
    public boolean isActive() { return active; }
}
