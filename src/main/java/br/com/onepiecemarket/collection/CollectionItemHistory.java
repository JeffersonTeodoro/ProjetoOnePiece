package br.com.onepiecemarket.collection;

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
@Table(name = "collection_item_history", schema = "onepiece_market")
public class CollectionItemHistory {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "collection_id", nullable = false)
    private PersonalCollection collection;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "collection_item_id")
    private CollectionItem item;

    @Column(name = "event_type", nullable = false, length = 30)
    private String eventType;

    @Column(name = "old_quantity")
    private Integer oldQuantity;

    @Column(name = "new_quantity")
    private Integer newQuantity;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected CollectionItemHistory() {
    }

    public CollectionItemHistory(
            PersonalCollection collection,
            CollectionItem item,
            String eventType,
            Integer oldQuantity,
            Integer newQuantity) {
        this.id = UUID.randomUUID();
        this.collection = collection;
        this.item = item;
        this.eventType = eventType;
        this.oldQuantity = oldQuantity;
        this.newQuantity = newQuantity;
    }

    public CollectionItem getItem() { return item; }
    public String getEventType() { return eventType; }
    public Integer getOldQuantity() { return oldQuantity; }
    public Integer getNewQuantity() { return newQuantity; }
    public Instant getCreatedAt() { return createdAt; }
}
