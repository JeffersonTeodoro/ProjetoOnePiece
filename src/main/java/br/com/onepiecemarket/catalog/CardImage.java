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
import java.util.UUID;

@Entity
@Table(
        name = "card_images",
        schema = "onepiece_market",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_card_image",
                columnNames = {"printing_id", "image_url"}))
public class CardImage {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "printing_id", nullable = false)
    private CardPrinting printing;

    @Column(name = "image_url", nullable = false, columnDefinition = "text")
    private String imageUrl;

    @Column(name = "image_type", nullable = false, length = 40)
    private String imageType;

    @Column(length = 16)
    private String language;

    @Column(nullable = false, length = 40)
    private String source;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CardImage() {
    }

    public CardImage(CardPrinting printing, String imageUrl, String imageType, String language, String source) {
        this.id = UUID.randomUUID();
        this.printing = printing;
        this.imageUrl = imageUrl;
        this.imageType = imageType;
        this.language = language;
        this.source = source;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public String getImageUrl() { return imageUrl; }
    public String getImageType() { return imageType; }
}
