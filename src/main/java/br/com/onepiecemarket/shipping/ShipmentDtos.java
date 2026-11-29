package br.com.onepiecemarket.shipping;

import java.time.Instant;
import java.util.UUID;

public final class ShipmentDtos {
    private ShipmentDtos() {
    }

    public record ShipmentResponse(
            UUID id,
            UUID sellerOrderId,
            ShipmentStatus status,
            String provider,
            String carrier,
            String trackingCode,
            Instant updatedAt) {
    }
}
