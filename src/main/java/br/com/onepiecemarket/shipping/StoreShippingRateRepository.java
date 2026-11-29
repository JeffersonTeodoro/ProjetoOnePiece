package br.com.onepiecemarket.shipping;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StoreShippingRateRepository extends JpaRepository<StoreShippingRate, UUID> {

    List<StoreShippingRate> findAllByStore_IdOrderByPostalCodeStartAsc(UUID storeId);

    Optional<StoreShippingRate> findByIdAndStore_Id(UUID id, UUID storeId);

    @Query("""
            select rate from StoreShippingRate rate
            where rate.store.id = :storeId
              and rate.active = true
              and rate.postalCodeStart <= :postalCode
              and rate.postalCodeEnd >= :postalCode
            """)
    List<StoreShippingRate> findActiveForPostalCode(
            @Param("storeId") UUID storeId,
            @Param("postalCode") String postalCode);

    @Query("""
            select case when count(rate) > 0 then true else false end
            from StoreShippingRate rate
            where rate.store.id = :storeId
              and rate.active = true
              and (:excludedId is null or rate.id <> :excludedId)
              and rate.postalCodeStart <= :postalCodeEnd
              and rate.postalCodeEnd >= :postalCodeStart
            """)
    boolean existsActiveOverlap(
            @Param("storeId") UUID storeId,
            @Param("postalCodeStart") String postalCodeStart,
            @Param("postalCodeEnd") String postalCodeEnd,
            @Param("excludedId") UUID excludedId);
}
