package br.com.onepiecemarket.listing;

import br.com.onepiecemarket.auth.MarketplaceUserDetails;
import br.com.onepiecemarket.listing.ListingDtos.CreateListingRequest;
import br.com.onepiecemarket.listing.ListingDtos.ListingResponse;
import br.com.onepiecemarket.listing.ListingDtos.StatusRequest;
import br.com.onepiecemarket.listing.ListingDtos.UpdateListingRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/listings")
@Validated
public class ListingController {

    private final ListingService listingService;

    public ListingController(ListingService listingService) {
        this.listingService = listingService;
    }

    @GetMapping
    public Page<ListingResponse> search(
            @RequestParam(required = false) UUID printingId,
            @RequestParam(required = false) UUID storeId,
            @DecimalMin("0.00") @RequestParam(required = false) BigDecimal minimumPrice,
            @DecimalMin("0.00") @RequestParam(required = false) BigDecimal maximumPrice,
            @Min(0) @RequestParam(defaultValue = "0") int page,
            @Min(1) @Max(100) @RequestParam(defaultValue = "20") int size) {
        return listingService.search(
                printingId, storeId, minimumPrice, maximumPrice, PageRequest.of(page, size));
    }

    @GetMapping("/seller")
    @PreAuthorize("isAuthenticated()")
    public Page<ListingResponse> sellerListings(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @RequestParam UUID storeId,
            @Min(0) @RequestParam(defaultValue = "0") int page,
            @Min(1) @Max(100) @RequestParam(defaultValue = "50") int size) {
        return listingService.searchForStore(
                principal.getUserId(), storeId, PageRequest.of(page, size));
    }

    @GetMapping("/{id}")
    public ListingResponse details(@PathVariable UUID id) {
        return listingService.getPublicListing(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ListingResponse create(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @Valid @RequestBody CreateListingRequest request) {
        return listingService.create(principal.getUserId(), request);
    }

    @PutMapping("/{id}")
    public ListingResponse update(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateListingRequest request) {
        return listingService.update(principal.getUserId(), id, request);
    }

    @PatchMapping("/{id}/status")
    public ListingResponse status(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody StatusRequest request) {
        return listingService.changeStatus(principal.getUserId(), id, request.status());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id) {
        listingService.remove(principal.getUserId(), id);
    }
}
