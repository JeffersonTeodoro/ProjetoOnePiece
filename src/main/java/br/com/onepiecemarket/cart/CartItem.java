package br.com.onepiecemarket.cart;

import br.com.onepiecemarket.listing.Listing;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cart_items", schema = "onepiece_market")
public class CartItem {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cart_id", nullable = false)
    private Cart cart;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "listing_id", nullable = false)
    private Listing listing;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected CartItem() {
    }

    public CartItem(Cart cart, Listing listing, int quantity) {
        this.id = UUID.randomUUID();
        this.cart = cart;
        this.listing = listing;
        this.quantity = quantity;
    }

    public void setQuantity(int quantity) { this.quantity = quantity; }
    public UUID getId() { return id; }
    public Cart getCart() { return cart; }
    public Listing getListing() { return listing; }
    public int getQuantity() { return quantity; }
}
