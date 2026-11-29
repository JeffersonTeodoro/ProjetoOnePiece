package br.com.onepiecemarket.collection;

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
@Table(name = "collection_price_snapshots", schema = "onepiece_market")
public class CollectionPriceSnapshot {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "collection_id", nullable = false)
    private PersonalCollection collection;

    @Column(name = "estimated_value", nullable = false, precision = 14, scale = 2)
    private BigDecimal estimatedValue;

    @Column(nullable = false, length = 60)
    private String source;

    @Column(name = "captured_at", nullable = false)
    private Instant capturedAt;

    protected CollectionPriceSnapshot() {
    }

    public CollectionPriceSnapshot(PersonalCollection collection, BigDecimal estimatedValue, String source) {
        this.id = UUID.randomUUID();
        this.collection = collection;
        this.estimatedValue = estimatedValue;
        this.source = source;
        this.capturedAt = Instant.now();
    }

    public BigDecimal getEstimatedValue() { return estimatedValue; }
    public String getSource() { return source; }
    public Instant getCapturedAt() { return capturedAt; }
}
