package br.com.onepiecemarket.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "cards",
        schema = "onepiece_market",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_cards_source_external",
                columnNames = {"source", "external_id"}))
public class Card {

    @Id
    private UUID id;

    @Column(nullable = false, length = 40)
    private String source;

    @Column(name = "external_id", length = 100)
    private String externalId;

    @Column(nullable = false, length = 240)
    private String name;

    @Column(name = "name_alt", length = 240)
    private String nameAlt;

    @Column(name = "character_name", length = 240)
    private String characterName;

    @Column(name = "card_code", length = 80)
    private String cardCode;

    @Column(length = 80)
    private String rarity;

    @Column(name = "card_type", length = 120)
    private String cardType;

    @Column(length = 120)
    private String colors;

    private Integer cost;
    private Integer power;

    @Column(name = "counter_value")
    private Integer counterValue;

    @Column(length = 80)
    private String attribute;

    @Column(length = 240)
    private String artist;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Card() {
    }

    public Card(String source, String externalId, String name) {
        this.id = UUID.randomUUID();
        this.source = source;
        this.externalId = externalId;
        this.name = name;
    }

    public void updateSearchData(String name, String nameAlt, String cardCode, String rarity) {
        this.name = name;
        this.nameAlt = nameAlt;
        this.cardCode = cardCode;
        this.rarity = rarity;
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
    public String getSource() { return source; }
    public String getExternalId() { return externalId; }
    public String getName() { return name; }
    public String getNameAlt() { return nameAlt; }
    public String getCharacterName() { return characterName; }
    public String getCardCode() { return cardCode; }
    public String getRarity() { return rarity; }
    public String getCardType() { return cardType; }
    public String getArtist() { return artist; }
}
