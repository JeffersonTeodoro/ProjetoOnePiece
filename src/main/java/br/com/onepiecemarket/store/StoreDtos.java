package br.com.onepiecemarket.store;

import br.com.onepiecemarket.seller.SellerStatus;
import br.com.onepiecemarket.seller.SellerType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public final class StoreDtos {

    private StoreDtos() {
    }

    public record AddressRequest(
            @NotBlank @Size(max = 200) String street,
            @NotBlank @Size(max = 30) String number,
            @Size(max = 100) String complement,
            @NotBlank @Size(max = 100) String district,
            @NotBlank @Size(max = 100) String city,
            @NotBlank @Size(max = 100) String state,
            @NotBlank @Size(max = 20) String postalCode,
            @NotBlank @Pattern(regexp = "^[A-Za-z]{2}$") String countryCode) {
    }

    public record CreateStoreRequest(
            @NotNull SellerType sellerType,
            @NotBlank @Size(max = 160) String displayName,
            @Size(max = 200) String legalName,
            @NotBlank @Size(max = 160) String name,
            @NotBlank @Size(max = 100)
                    @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$") String slug,
            @Size(max = 2000) String description,
            @Valid AddressRequest address,
            @Email @Size(max = 320) String publicContactEmail,
            @Size(max = 30) String publicContactPhone) {
    }

    public record UpdateStoreRequest(
            @NotBlank @Size(max = 160) String name,
            @Size(max = 2000) String description,
            @Valid AddressRequest address,
            @Email @Size(max = 320) String publicContactEmail,
            @Size(max = 30) String publicContactPhone) {
    }

    public record AddMemberRequest(
            @NotBlank @Email @Size(max = 320) String email,
            @NotNull StoreMemberRole role) {
    }

    public record AddressResponse(
            String street,
            String number,
            String complement,
            String district,
            String city,
            String state,
            String postalCode,
            String countryCode) {
        static AddressResponse from(StoreAddress address) {
            if (address == null) {
                return null;
            }
            return new AddressResponse(
                    address.getStreet(),
                    address.getNumber(),
                    address.getComplement(),
                    address.getDistrict(),
                    address.getCity(),
                    address.getState(),
                    address.getPostalCode(),
                    address.getCountryCode());
        }
    }

    public record StoreResponse(
            UUID id,
            String name,
            String slug,
            String description,
            StoreStatus status,
            SellerType sellerType,
            SellerStatus sellerStatus,
            AddressResponse address,
            String publicContactEmail,
            String publicContactPhone) {
    }

    public record PublicStoreResponse(
            UUID id,
            String name,
            String slug,
            String description,
            SellerType sellerType,
            String city,
            String state,
            String publicContactEmail,
            String publicContactPhone) {
    }

    public record MemberResponse(UUID userId, String email, String name, StoreMemberRole role) {
    }

    public record MemberListResponse(UUID storeId, List<MemberResponse> members) {
    }
}
