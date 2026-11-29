package br.com.onepiecemarket.collection;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CollectionItemRepository extends JpaRepository<CollectionItem, UUID> {

    @Query("""
            select item from CollectionItem item
            join fetch item.printing printing
            join fetch printing.card card
            join fetch printing.edition edition
            left join fetch item.category category
            where item.collection.id = :collectionId
              and (:name is null or lower(card.name) like lower(concat('%', :name, '%'))
                   or lower(card.nameAlt) like lower(concat('%', :name, '%')))
              and (:edition is null or lower(edition.code) = lower(:edition))
              and (:rarity is null or lower(printing.rarity) = lower(:rarity))
              and (:characterName is null or lower(card.characterName) like lower(concat('%', :characterName, '%')))
              and (:favorite is null or item.favorite = :favorite)
            """)
    Page<CollectionItem> search(
            @Param("collectionId") UUID collectionId,
            @Param("name") String name,
            @Param("edition") String edition,
            @Param("rarity") String rarity,
            @Param("characterName") String characterName,
            @Param("favorite") Boolean favorite,
            Pageable pageable);

    @Query("""
            select item from CollectionItem item
            join fetch item.printing printing
            join fetch printing.card
            join fetch printing.edition
            left join fetch item.category
            where item.id = :itemId and item.collection.id = :collectionId
            """)
    Optional<CollectionItem> findItem(
            @Param("itemId") UUID itemId,
            @Param("collectionId") UUID collectionId);

    Optional<CollectionItem> findByCollection_IdAndPrinting_IdAndConditionAndLanguageAndVariant(
            UUID collectionId,
            UUID printingId,
            br.com.onepiecemarket.listing.CardCondition condition,
            String language,
            String variant);

    @Query("""
            select item from CollectionItem item
            join fetch item.printing printing
            join fetch printing.card
            join fetch printing.edition
            where item.collection.id = :collectionId
            order by item.createdAt desc
            """)
    List<CollectionItem> findAllItems(@Param("collectionId") UUID collectionId);

    boolean existsByIdAndCollection_Id(UUID id, UUID collectionId);
}
