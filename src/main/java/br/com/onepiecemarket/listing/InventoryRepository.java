package br.com.onepiecemarket.listing;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface InventoryRepository extends JpaRepository<Inventory, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select inventory from Inventory inventory where inventory.listingId = :listingId")
    Optional<Inventory> findByListingIdForUpdate(@Param("listingId") UUID listingId);

    @Modifying
    @Query("""
            update Inventory inventory
            set inventory.available = inventory.available - :quantity,
                inventory.reserved = inventory.reserved + :quantity
            where inventory.listingId = :listingId and inventory.available >= :quantity
            """)
    int reserve(@Param("listingId") UUID listingId, @Param("quantity") int quantity);

    @Modifying
    @Query("""
            update Inventory inventory
            set inventory.available = inventory.available + :quantity,
                inventory.reserved = inventory.reserved - :quantity
            where inventory.listingId = :listingId and inventory.reserved >= :quantity
            """)
    int release(@Param("listingId") UUID listingId, @Param("quantity") int quantity);

    @Modifying
    @Query("""
            update Inventory inventory
            set inventory.reserved = inventory.reserved - :quantity
            where inventory.listingId = :listingId and inventory.reserved >= :quantity
            """)
    int commitReserved(@Param("listingId") UUID listingId, @Param("quantity") int quantity);
}
