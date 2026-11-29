package br.com.onepiecemarket.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EditionRepository extends JpaRepository<Edition, UUID> {
    Optional<Edition> findBySourceAndCode(String source, String code);
    Optional<Edition> findBySourceAndExternalId(String source, String externalId);
}
