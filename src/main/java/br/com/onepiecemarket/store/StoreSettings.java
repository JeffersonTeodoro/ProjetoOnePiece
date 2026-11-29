package br.com.onepiecemarket.store;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "store_settings", schema = "onepiece_market")
public class StoreSettings {

    @Id
    @Column(name = "store_id")
    private UUID storeId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "store_id")
    private Store store;

    @Column(name = "public_contact_email", length = 320)
    private String publicContactEmail;

    @Column(name = "public_contact_phone", length = 30)
    private String publicContactPhone;

    @Column(name = "accepts_orders", nullable = false)
    private boolean acceptsOrders = true;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected StoreSettings() {
    }

    public StoreSettings(Store store) {
        this.store = store;
    }

    public void update(String publicContactEmail, String publicContactPhone) {
        this.publicContactEmail = publicContactEmail;
        this.publicContactPhone = publicContactPhone;
    }

    public String getPublicContactEmail() {
        return publicContactEmail;
    }

    public String getPublicContactPhone() {
        return publicContactPhone;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
