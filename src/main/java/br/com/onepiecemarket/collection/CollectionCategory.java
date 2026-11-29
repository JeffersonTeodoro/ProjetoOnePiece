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
@Table(name = "collection_categories", schema = "onepiece_market")
public class CollectionCategory {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "collection_id", nullable = false)
    private PersonalCollection collection;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected CollectionCategory() {
    }

    public CollectionCategory(PersonalCollection collection, String name) {
        this.id = UUID.randomUUID();
        this.collection = collection;
        this.name = name;
    }

    public UUID getId() { return id; }
    public PersonalCollection getCollection() { return collection; }
    public String getName() { return name; }
}
