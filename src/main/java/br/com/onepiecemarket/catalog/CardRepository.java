package br.com.onepiecemarket.catalog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CardRepository extends JpaRepository<Card, UUID> {

    Optional<Card> findBySourceAndExternalId(String source, String externalId);

    @Query("""
            select distinct card from Card card
            left join CardPrinting printing on printing.card = card
            left join printing.edition edition
            where (:name = '' or lower(card.name) like lower(concat('%', :name, '%'))
                or lower(card.nameAlt) like lower(concat('%', :name, '%')))
              and (:code = '' or lower(card.cardCode) like lower(concat('%', :code, '%'))
                or lower(printing.collectorNumber) like lower(concat('%', :code, '%')))
              and (:characterName = '' or lower(card.characterName) like lower(concat('%', :characterName, '%')))
              and (:rarity = '' or lower(printing.rarity) = lower(:rarity))
              and (:editionCode = '' or lower(edition.code) = lower(:editionCode))
            """)
    Page<Card> search(
            @Param("name") String name,
            @Param("code") String code,
            @Param("characterName") String characterName,
            @Param("rarity") String rarity,
            @Param("editionCode") String editionCode,
            Pageable pageable);
}
