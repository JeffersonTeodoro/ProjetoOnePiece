package br.com.onepiecemarket.user;

import br.com.onepiecemarket.auth.MarketplaceUserDetails;
import br.com.onepiecemarket.user.AddressDtos.AddressRequest;
import br.com.onepiecemarket.user.AddressDtos.AddressResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users/me/addresses")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    public List<AddressResponse> list(@AuthenticationPrincipal MarketplaceUserDetails principal) {
        return addressService.list(principal.getUserId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse create(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @Valid @RequestBody AddressRequest request) {
        return addressService.create(principal.getUserId(), request);
    }

    @PutMapping("/{id}")
    public AddressResponse update(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody AddressRequest request) {
        return addressService.update(principal.getUserId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id) {
        addressService.delete(principal.getUserId(), id);
    }
}
