package br.com.onepiecemarket.cart;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CartItemRepository extends JpaRepository<CartItem, UUID> {

    @Query("""
            select item from CartItem item
            join fetch item.listing listing
            join fetch listing.printing printing
            join fetch printing.card
            join fetch printing.edition
            join fetch listing.store
            where item.cart.id = :cartId
            order by item.createdAt
            """)
    List<CartItem> findAllItems(@Param("cartId") UUID cartId);

    Optional<CartItem> findByCart_IdAndListing_Id(UUID cartId, UUID listingId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select item from CartItem item where item.id = :id and item.cart.id = :cartId")
    Optional<CartItem> findOwnedForUpdate(@Param("id") UUID id, @Param("cartId") UUID cartId);

    void deleteByCart_Id(UUID cartId);
}
