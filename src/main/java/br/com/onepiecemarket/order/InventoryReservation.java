package br.com.onepiecemarket.order;

import br.com.onepiecemarket.listing.Listing;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_reservations", schema = "onepiece_market")
public class InventoryReservation {

    public enum Status { ACTIVE, COMMITTED, RELEASED, EXPIRED }

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "listing_id", nullable = false)
    private Listing listing;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(nullable = false)
    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected InventoryReservation() {
    }

    public InventoryReservation(Listing listing, Order order, int quantity, Instant expiresAt) {
        this.id = UUID.randomUUID();
        this.listing = listing;
        this.order = order;
        this.quantity = quantity;
        this.status = Status.ACTIVE;
        this.expiresAt = expiresAt;
    }

    public UUID getId() { return id; }
    public Listing getListing() { return listing; }
    public Order getOrder() { return order; }
    public int getQuantity() { return quantity; }
    public Status getStatus() { return status; }
    public Instant getExpiresAt() { return expiresAt; }
    public void changeStatus(Status status) { this.status = status; }
}
