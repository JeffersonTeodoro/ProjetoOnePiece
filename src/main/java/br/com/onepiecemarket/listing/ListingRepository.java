package br.com.onepiecemarket.listing;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ListingRepository extends JpaRepository<Listing, UUID> {

    @Query("""
            select listing from Listing listing
            join fetch listing.printing printing
            join fetch printing.card
            join fetch printing.edition
            join fetch listing.store store
            join fetch store.sellerProfile seller
            where listing.status = 'ACTIVE'
              and store.status = 'APPROVED'
              and seller.status = 'APPROVED'
              and (:printingId is null or printing.id = :printingId)
              and (:storeId is null or store.id = :storeId)
              and (:minimumPrice is null or listing.unitPrice >= :minimumPrice)
              and (:maximumPrice is null or listing.unitPrice <= :maximumPrice)
            """)
    Page<Listing> search(
            @Param("printingId") UUID printingId,
            @Param("storeId") UUID storeId,
            @Param("minimumPrice") java.math.BigDecimal minimumPrice,
            @Param("maximumPrice") java.math.BigDecimal maximumPrice,
            Pageable pageable);

    @Query("""
            select listing from Listing listing
            join fetch listing.printing printing
            join fetch printing.card
            join fetch printing.edition
            join fetch listing.store
            where listing.id = :id and listing.status = 'ACTIVE'
            """)
    Optional<Listing> findActiveDetails(@Param("id") UUID id);

    @Query("""
            select listing from Listing listing
            join fetch listing.printing printing
            join fetch printing.card
            join fetch printing.edition
            join fetch listing.store
            where listing.id = :id
            """)
    Optional<Listing> findDetails(@Param("id") UUID id);

    Optional<Listing> findByIdAndStore_Id(UUID id, UUID storeId);

    Page<Listing> findByStore_IdOrderByCreatedAtDesc(UUID storeId, Pageable pageable);
}
