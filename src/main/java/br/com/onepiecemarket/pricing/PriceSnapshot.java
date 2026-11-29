package br.com.onepiecemarket.pricing;

import br.com.onepiecemarket.catalog.CardPrinting;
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
@Table(name = "price_snapshots", schema = "onepiece_market")
public class PriceSnapshot {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "printing_id", nullable = false)
    private CardPrinting printing;

    @Column(nullable = false, length = 60)
    private String source;

    @Column(name = "price_kind", nullable = false, length = 30)
    private String priceKind;

    @Column(nullable = false, length = 40)
    private String finish;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "minimum_price", precision = 12, scale = 2)
    private BigDecimal minimumPrice;

    @Column(name = "average_price", precision = 12, scale = 2)
    private BigDecimal averagePrice;

    @Column(name = "maximum_price", precision = 12, scale = 2)
    private BigDecimal maximumPrice;

    @Column(name = "observed_at", nullable = false)
    private Instant observedAt;

    protected PriceSnapshot() {
    }

    public PriceSnapshot(
            CardPrinting printing,
            String source,
            String priceKind,
            String finish,
            String currency,
            BigDecimal minimumPrice,
            BigDecimal averagePrice,
            BigDecimal maximumPrice,
            Instant observedAt) {
        this.id = UUID.randomUUID();
        this.printing = printing;
        this.source = source;
        this.priceKind = priceKind;
        this.finish = finish;
        this.currency = currency;
        this.minimumPrice = minimumPrice;
        this.averagePrice = averagePrice;
        this.maximumPrice = maximumPrice;
        this.observedAt = observedAt;
    }

    public UUID getId() { return id; }
    public CardPrinting getPrinting() { return printing; }
    public String getSource() { return source; }
    public String getPriceKind() { return priceKind; }
    public String getFinish() { return finish; }
    public String getCurrency() { return currency; }
    public BigDecimal getMinimumPrice() { return minimumPrice; }
    public BigDecimal getAveragePrice() { return averagePrice; }
    public BigDecimal getMaximumPrice() { return maximumPrice; }
    public Instant getObservedAt() { return observedAt; }
}
