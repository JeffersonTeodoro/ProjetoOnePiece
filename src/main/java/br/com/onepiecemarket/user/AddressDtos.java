package br.com.onepiecemarket.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class AddressDtos {

    private AddressDtos() {
    }

    public record AddressRequest(
            @NotBlank @Size(max = 80) String label,
            @NotBlank @Size(max = 160) String recipient,
            @NotBlank @Size(max = 30) String phone,
            @NotBlank @Size(max = 200) String street,
            @NotBlank @Size(max = 30) String number,
            @Size(max = 100) String complement,
            @NotBlank @Size(max = 100) String district,
            @NotBlank @Size(max = 100) String city,
            @NotBlank @Size(max = 100) String state,
            @NotBlank @Size(max = 20) String postalCode,
            @NotBlank @Pattern(regexp = "^[A-Za-z]{2}$") String countryCode,
            boolean defaultAddress) {
    }

    public record AddressResponse(
            UUID id,
            String label,
            String recipient,
            String phone,
            String street,
            String number,
            String complement,
            String district,
            String city,
            String state,
            String postalCode,
            String countryCode,
            boolean defaultAddress,
            Instant createdAt) {

        static AddressResponse from(Address address) {
            return new AddressResponse(
                    address.getId(), address.getLabel(), address.getRecipient(), address.getPhone(),
                    address.getStreet(), address.getNumber(), address.getComplement(), address.getDistrict(),
                    address.getCity(), address.getState(), address.getPostalCode(), address.getCountryCode(),
                    address.isDefaultAddress(), address.getCreatedAt());
        }
    }
}
