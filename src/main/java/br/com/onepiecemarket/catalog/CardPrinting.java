package br.com.onepiecemarket.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "card_printings",
        schema = "onepiece_market",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_card_printing",
                columnNames = {"card_id", "edition_id", "collector_number", "variant", "language", "finish"}))
public class CardPrinting {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "card_id", nullable = false)
    private Card card;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "edition_id", nullable = false)
    private Edition edition;

    @Column(nullable = false, length = 40)
    private String source;

    @Column(name = "external_id", length = 100)
    private String externalId;

    @Column(name = "collector_number", nullable = false, length = 80)
    private String collectorNumber;

    @Column(length = 80)
    private String rarity;

    @Column(name = "rarity_code", length = 40)
    private String rarityCode;

    @Column(length = 240)
    private String artist;

    @Column(name = "release_date")
    private LocalDate releaseDate;

    @Column(nullable = false, length = 100)
    private String variant;

    @Column(name = "is_alternate_art", nullable = false)
    private boolean alternateArt;

    @Column(length = 16)
    private String language;

    @Column(length = 40)
    private String finish;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CardPrinting() {
    }

    public CardPrinting(
            Card card,
            Edition edition,
            String source,
            String externalId,
            String collectorNumber,
            String rarity,
            String rarityCode,
            String artist,
            LocalDate releaseDate,
            String variant,
            boolean alternateArt,
            String language,
            String finish) {
        this.id = UUID.randomUUID();
        this.card = card;
        this.edition = edition;
        this.source = source;
        this.externalId = externalId;
        this.collectorNumber = collectorNumber;
        this.rarity = rarity;
        this.rarityCode = rarityCode;
        this.artist = artist;
        this.releaseDate = releaseDate;
        this.variant = variant;
        this.alternateArt = alternateArt;
        this.language = language;
        this.finish = finish;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Card getCard() { return card; }
    public Edition getEdition() { return edition; }
    public String getCollectorNumber() { return collectorNumber; }
    public String getRarity() { return rarity; }
    public String getRarityCode() { return rarityCode; }
    public String getArtist() { return artist; }
    public LocalDate getReleaseDate() { return releaseDate; }
    public String getVariant() { return variant; }
    public boolean isAlternateArt() { return alternateArt; }
    public String getLanguage() { return language; }
    public String getFinish() { return finish; }
}
