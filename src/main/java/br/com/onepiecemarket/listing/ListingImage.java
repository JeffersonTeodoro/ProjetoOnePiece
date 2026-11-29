package br.com.onepiecemarket.listing;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "listing_images", schema = "onepiece_market")
public class ListingImage {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "listing_id", nullable = false)
    private Listing listing;

    @Column(name = "image_url", nullable = false, columnDefinition = "text")
    private String imageUrl;

    @Column(nullable = false)
    private int position;

    protected ListingImage() {
    }

    public ListingImage(Listing listing, String imageUrl, int position) {
        this.id = UUID.randomUUID();
        this.listing = listing;
        this.imageUrl = imageUrl;
        this.position = position;
    }

    public String getImageUrl() { return imageUrl; }
    public int getPosition() { return position; }
}
