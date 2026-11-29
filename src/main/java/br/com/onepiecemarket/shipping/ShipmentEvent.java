package br.com.onepiecemarket.shipping;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "shipment_events", schema = "onepiece_market")
public class ShipmentEvent {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shipment_id", nullable = false)
    private Shipment shipment;

    @Column(name = "provider_event_id", length = 200)
    private String providerEventId;

    @Column(nullable = false, length = 60)
    private String provider;

    @Column(nullable = false, length = 24)
    private String status;

    @Column(length = 1000)
    private String description;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ShipmentEvent() {
    }

    public ShipmentEvent(
            Shipment shipment,
            String provider,
            String providerEventId,
            ShipmentStatus status,
            String description,
            Instant occurredAt) {
        this.id = UUID.randomUUID();
        this.shipment = shipment;
        this.provider = provider;
        this.providerEventId = providerEventId;
        this.status = status.name();
        this.description = description;
        this.occurredAt = occurredAt;
    }
}
