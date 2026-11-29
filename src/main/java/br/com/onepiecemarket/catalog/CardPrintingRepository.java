package br.com.onepiecemarket.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CardPrintingRepository extends JpaRepository<CardPrinting, UUID> {

    @Query("""
            select printing from CardPrinting printing
            join fetch printing.card
            join fetch printing.edition
            where printing.card.id = :cardId
            order by printing.edition.releaseDate desc nulls last, printing.collectorNumber
            """)
    List<CardPrinting> findByCardId(@Param("cardId") UUID cardId);

    Optional<CardPrinting> findBySourceAndExternalId(String source, String externalId);

    Optional<CardPrinting> findByCardAndEditionAndCollectorNumberAndVariantAndLanguageAndFinish(
            Card card,
            Edition edition,
            String collectorNumber,
            String variant,
            String language,
            String finish);
}
