package br.com.onepiecemarket.integration.liga;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.UUID;

public interface LigaApiUsageRepository extends JpaRepository<LigaApiUsage, UUID> {
    Page<LigaApiUsage> findByProviderAndRequestedAtAfterOrderByRequestedAtDesc(
            String provider,
            Instant since,
            Pageable pageable);
}
