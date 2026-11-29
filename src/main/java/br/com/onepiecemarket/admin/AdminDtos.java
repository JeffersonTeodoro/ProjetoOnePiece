package br.com.onepiecemarket.admin;

import br.com.onepiecemarket.seller.SellerStatus;
import br.com.onepiecemarket.store.StoreStatus;
import br.com.onepiecemarket.listing.ListingStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public final class AdminDtos {
    private AdminDtos() {
    }

    public record StatusRequest(@NotNull StoreStatus status, SellerStatus sellerStatus) {
    }

    public record UserStatusRequest(boolean enabled) {
    }

    public record CommissionRequest(
            @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal percent) {
    }

    public record ListingModerationRequest(@NotNull ListingStatus status) {
    }

    public record AdminUserResponse(UUID id, String email, String firstName, String lastName, boolean enabled) {
    }

    public record ApiUsageResponse(
            String provider, String operation, long requests, long failures, long credits, String lastRequestAt) {
    }
}
