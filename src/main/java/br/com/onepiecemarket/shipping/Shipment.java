package br.com.onepiecemarket.shipping;

import br.com.onepiecemarket.order.SellerOrder;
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

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "shipments", schema = "onepiece_market")
public class Shipment {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_order_id", nullable = false, unique = true)
    private SellerOrder sellerOrder;

    @Column(length = 60)
    private String provider;

    @Column(name = "provider_shipment_id", length = 200)
    private String providerShipmentId;

    @Column(name = "tracking_code", length = 120)
    private String trackingCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ShipmentStatus status = ShipmentStatus.PENDING;

    @Column(length = 120)
    private String carrier;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Shipment() {
    }

    public Shipment(SellerOrder sellerOrder) {
        this.id = UUID.randomUUID();
        this.sellerOrder = sellerOrder;
    }

    public void labelCreated(String provider, String providerShipmentId, String trackingCode, String carrier) {
        if (status != ShipmentStatus.PENDING) {
            throw new IllegalStateException("A shipment label can only be created once");
        }
        this.provider = provider;
        this.providerShipmentId = providerShipmentId;
        this.trackingCode = trackingCode;
        this.carrier = carrier;
        this.status = ShipmentStatus.LABEL_CREATED;
    }

    public void updateStatus(ShipmentStatus status) {
        if (this.status == ShipmentStatus.DELIVERED || this.status == ShipmentStatus.CANCELLED) {
            throw new IllegalStateException("A terminal shipment cannot change status");
        }
        boolean allowed = switch (this.status) {
            case PENDING -> status == ShipmentStatus.CANCELLED;
            case LABEL_CREATED -> status == ShipmentStatus.SHIPPED
                    || status == ShipmentStatus.IN_TRANSIT
                    || status == ShipmentStatus.DELIVERED
                    || status == ShipmentStatus.EXCEPTION
                    || status == ShipmentStatus.CANCELLED;
            case SHIPPED -> status == ShipmentStatus.IN_TRANSIT
                    || status == ShipmentStatus.DELIVERED
                    || status == ShipmentStatus.EXCEPTION
                    || status == ShipmentStatus.CANCELLED;
            case IN_TRANSIT -> status == ShipmentStatus.DELIVERED
                    || status == ShipmentStatus.EXCEPTION
                    || status == ShipmentStatus.CANCELLED;
            case EXCEPTION -> status == ShipmentStatus.IN_TRANSIT
                    || status == ShipmentStatus.SHIPPED
                    || status == ShipmentStatus.DELIVERED
                    || status == ShipmentStatus.CANCELLED;
            case DELIVERED, CANCELLED -> false;
        };
        if (!allowed) {
            throw new IllegalStateException("Shipment status transition is not allowed");
        }
        this.status = status;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public SellerOrder getSellerOrder() { return sellerOrder; }
    public String getProvider() { return provider; }
    public String getProviderShipmentId() { return providerShipmentId; }
    public String getTrackingCode() { return trackingCode; }
    public ShipmentStatus getStatus() { return status; }
    public String getCarrier() { return carrier; }
    public Instant getUpdatedAt() { return updatedAt; }
}
