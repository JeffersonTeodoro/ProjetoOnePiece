package br.com.onepiecemarket.order;

import br.com.onepiecemarket.catalog.CardPrinting;
import br.com.onepiecemarket.listing.CardCondition;
import br.com.onepiecemarket.listing.Listing;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "order_items", schema = "onepiece_market")
public class OrderItem {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_order_id", nullable = false)
    private SellerOrder sellerOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "listing_id", nullable = false)
    private Listing listing;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "printing_id", nullable = false)
    private CardPrinting printing;

    @Column(name = "title_snapshot", nullable = false, length = 240)
    private String titleSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private CardCondition condition;

    @Column(nullable = false, length = 16)
    private String language;

    @Column(nullable = false, length = 100)
    private String variant;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "line_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal lineTotal;

    protected OrderItem() {
    }

    public OrderItem(SellerOrder sellerOrder, Listing listing, int quantity) {
        this.id = UUID.randomUUID();
        this.sellerOrder = sellerOrder;
        this.listing = listing;
        this.printing = listing.getPrinting();
        this.titleSnapshot = listing.getTitle();
        this.condition = listing.getCondition();
        this.language = listing.getLanguage();
        this.variant = listing.getVariant();
        this.unitPrice = listing.getUnitPrice();
        this.quantity = quantity;
        this.lineTotal = listing.getUnitPrice().multiply(BigDecimal.valueOf(quantity));
    }

    public UUID getId() { return id; }
    public Listing getListing() { return listing; }
    public int getQuantity() { return quantity; }
    public String getTitleSnapshot() { return titleSnapshot; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public CardPrinting getPrinting() { return printing; }
}
