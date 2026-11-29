package br.com.onepiecemarket.store;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StoreMembershipRepository extends JpaRepository<StoreMembership, StoreMembershipId> {

    @Query("""
            select membership from StoreMembership membership
            join fetch membership.store store
            join fetch store.sellerProfile sellerProfile
            join fetch sellerProfile.user
            where membership.user.id = :userId
            order by membership.createdAt
            """)
    List<StoreMembership> findAllStoresForUser(@Param("userId") UUID userId);

    @Query("""
            select membership from StoreMembership membership
            join fetch membership.user
            where membership.id.storeId = :storeId
            order by membership.createdAt
            """)
    List<StoreMembership> findAllMembers(@Param("storeId") UUID storeId);

    @Query("""
            select membership from StoreMembership membership
            where membership.id.storeId = :storeId and membership.id.userId = :userId
            """)
    Optional<StoreMembership> findMembership(
            @Param("storeId") UUID storeId,
            @Param("userId") UUID userId);

    boolean existsByIdStoreIdAndIdUserId(UUID storeId, UUID userId);
}
