package br.com.onepiecemarket.collection;

import br.com.onepiecemarket.catalog.CardPrinting;
import br.com.onepiecemarket.listing.CardCondition;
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
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "collection_items", schema = "onepiece_market")
public class CollectionItem {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "collection_id", nullable = false)
    private PersonalCollection collection;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "printing_id", nullable = false)
    private CardPrinting printing;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private CollectionCategory category;

    @Column(nullable = false)
    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private CardCondition condition;

    @Column(nullable = false, length = 16)
    private String language;

    @Column(nullable = false, length = 100)
    private String variant;

    @Column(name = "paid_unit_price", precision = 12, scale = 2)
    private BigDecimal paidUnitPrice;

    @Column(name = "acquired_at")
    private LocalDate acquiredAt;

    @Column(nullable = false)
    private boolean favorite;

    @Column(length = 1000)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CollectionItem() {
    }

    public CollectionItem(
            PersonalCollection collection,
            CardPrinting printing,
            CollectionCategory category,
            int quantity,
            CardCondition condition,
            String language,
            String variant,
            BigDecimal paidUnitPrice,
            LocalDate acquiredAt,
            boolean favorite,
            String notes) {
        this.id = UUID.randomUUID();
        this.collection = collection;
        this.printing = printing;
        this.category = category;
        this.quantity = quantity;
        this.condition = condition;
        this.language = language;
        this.variant = variant;
        this.paidUnitPrice = paidUnitPrice;
        this.acquiredAt = acquiredAt;
        this.favorite = favorite;
        this.notes = notes;
    }

    public void update(
            int quantity,
            CardCondition condition,
            String language,
            String variant,
            BigDecimal paidUnitPrice,
            LocalDate acquiredAt,
            boolean favorite,
            String notes,
            CollectionCategory category) {
        this.quantity = quantity;
        this.condition = condition;
        this.language = language;
        this.variant = variant;
        this.paidUnitPrice = paidUnitPrice;
        this.acquiredAt = acquiredAt;
        this.favorite = favorite;
        this.notes = notes;
        this.category = category;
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
    public PersonalCollection getCollection() { return collection; }
    public CardPrinting getPrinting() { return printing; }
    public CollectionCategory getCategory() { return category; }
    public int getQuantity() { return quantity; }
    public CardCondition getCondition() { return condition; }
    public String getLanguage() { return language; }
    public String getVariant() { return variant; }
    public BigDecimal getPaidUnitPrice() { return paidUnitPrice; }
    public LocalDate getAcquiredAt() { return acquiredAt; }
    public boolean isFavorite() { return favorite; }
    public String getNotes() { return notes; }
}
