package br.com.onepiecemarket.shipping;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ShipmentEventRepository extends JpaRepository<ShipmentEvent, UUID> {
    boolean existsByProviderAndProviderEventId(String provider, String providerEventId);
}
