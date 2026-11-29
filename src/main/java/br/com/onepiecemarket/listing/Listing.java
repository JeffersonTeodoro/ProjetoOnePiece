package br.com.onepiecemarket.listing;

import br.com.onepiecemarket.catalog.CardPrinting;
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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "listings", schema = "onepiece_market")
public class Listing {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "printing_id", nullable = false)
    private CardPrinting printing;

    @Column(nullable = false, length = 240)
    private String title;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private CardCondition condition;

    @Column(nullable = false, length = 16)
    private String language;

    @Column(nullable = false, length = 100)
    private String variant;

    @Column(nullable = false, length = 40)
    private String finish;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ListingStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Listing() {
    }

    public Listing(
            Store store,
            CardPrinting printing,
            String title,
            String description,
            CardCondition condition,
            String language,
            String variant,
            String finish,
            BigDecimal unitPrice) {
        this.id = UUID.randomUUID();
        this.store = store;
        this.printing = printing;
        this.title = title;
        this.description = description;
        this.condition = condition;
        this.language = language;
        this.variant = variant;
        this.finish = finish;
        this.unitPrice = unitPrice;
        this.currency = "BRL";
        this.status = ListingStatus.DRAFT;
    }

    public void update(
            String title,
            String description,
            CardCondition condition,
            String language,
            String variant,
            String finish,
            BigDecimal unitPrice) {
        this.title = title;
        this.description = description;
        this.condition = condition;
        this.language = language;
        this.variant = variant;
        this.finish = finish;
        this.unitPrice = unitPrice;
    }

    public void changeStatus(ListingStatus status) {
        this.status = status;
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
    public CardPrinting getPrinting() { return printing; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public CardCondition getCondition() { return condition; }
    public String getLanguage() { return language; }
    public String getVariant() { return variant; }
    public String getFinish() { return finish; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public String getCurrency() { return currency; }
    public ListingStatus getStatus() { return status; }
}
