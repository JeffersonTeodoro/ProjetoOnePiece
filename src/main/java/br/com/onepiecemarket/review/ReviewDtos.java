package br.com.onepiecemarket.review;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class ReviewDtos {
    private ReviewDtos() {
    }

    public record CreateReviewRequest(
            @NotNull UUID sellerOrderId,
            @Min(1) @Max(5) int rating,
            @Size(max = 2000) String comment) {
    }

    public record ReviewResponse(
            UUID id, UUID storeId, int rating, String comment, Instant createdAt) {
    }

    public record DisputeRequest(
            @NotNull UUID sellerOrderId,
            @NotBlank @Size(max = 1000) String reason) {
    }

    public record ResolveDisputeRequest(
            @NotBlank @Size(max = 24) String status,
            @NotBlank @Size(max = 2000) String resolution) {
    }
}
