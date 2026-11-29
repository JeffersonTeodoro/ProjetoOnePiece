package br.com.onepiecemarket.store;

import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
public record StoreMembershipId(UUID storeId, UUID userId) implements Serializable {
}
