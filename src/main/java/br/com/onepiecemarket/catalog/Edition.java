package br.com.onepiecemarket.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "editions",
        schema = "onepiece_market",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_editions_source_code",
                columnNames = {"source", "code"}))
public class Edition {

    @Id
    private UUID id;

    @Column(nullable = false, length = 40)
    private String source;

    @Column(name = "external_id", length = 100)
    private String externalId;

    @Column(nullable = false, length = 40)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "name_en", length = 200)
    private String nameEn;

    @Column(name = "name_pt", length = 200)
    private String namePt;

    @Column(name = "release_date")
    private LocalDate releaseDate;

    @Column(name = "edition_group", length = 40)
    private String editionGroup;

    @Column(name = "grouped_under_code", length = 40)
    private String groupedUnderCode;

    @Column(name = "icon_url", columnDefinition = "text")
    private String iconUrl;

    @Column(name = "cards_url", columnDefinition = "text")
    private String cardsUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Edition() {
    }

    public Edition(String source, String externalId, String code, String name) {
        this.id = UUID.randomUUID();
        this.source = source;
        this.externalId = externalId;
        this.code = code;
        this.name = name;
    }

    public void update(
            String name,
            String nameEn,
            String namePt,
            LocalDate releaseDate,
            String editionGroup,
            String groupedUnderCode,
            String iconUrl,
            String cardsUrl) {
        this.name = name;
        this.nameEn = nameEn;
        this.namePt = namePt;
        this.releaseDate = releaseDate;
        this.editionGroup = editionGroup;
        this.groupedUnderCode = groupedUnderCode;
        this.iconUrl = iconUrl;
        this.cardsUrl = cardsUrl;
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
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getNameEn() { return nameEn; }
    public String getNamePt() { return namePt; }
    public LocalDate getReleaseDate() { return releaseDate; }
    public String getEditionGroup() { return editionGroup; }
    public String getGroupedUnderCode() { return groupedUnderCode; }
    public String getIconUrl() { return iconUrl; }
    public String getCardsUrl() { return cardsUrl; }
}
