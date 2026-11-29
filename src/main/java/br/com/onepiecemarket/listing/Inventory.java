package br.com.onepiecemarket.listing;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory", schema = "onepiece_market")
public class Inventory {

    @Id
    @Column(name = "listing_id")
    private UUID listingId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "listing_id")
    private Listing listing;

    @Column(nullable = false)
    private int available;

    @Column(nullable = false)
    private int reserved;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected Inventory() {
    }

    public Inventory(Listing listing, int available) {
        this.listing = listing;
        this.available = available;
    }

    public void adjustAvailable(int difference) {
        int updated = available + difference;
        if (updated < 0) {
            throw new IllegalArgumentException("Available stock cannot become negative");
        }
        available = updated;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public int getAvailable() { return available; }
    public int getReserved() { return reserved; }
}
