package br.com.onepiecemarket.shipping;

import br.com.onepiecemarket.auth.MarketplaceUserDetails;
import br.com.onepiecemarket.shipping.StoreShippingRateDtos.RateRequest;
import br.com.onepiecemarket.shipping.StoreShippingRateDtos.RateResponse;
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
@RequestMapping("/api/v1/stores/{storeId}/shipping-rates")
public class StoreShippingRateController {

    private final StoreShippingRateService service;

    public StoreShippingRateController(StoreShippingRateService service) {
        this.service = service;
    }

    @GetMapping
    public List<RateResponse> list(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID storeId) {
        return service.list(principal.getUserId(), storeId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RateResponse create(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID storeId,
            @Valid @RequestBody RateRequest request) {
        return service.create(principal.getUserId(), storeId, request);
    }

    @PutMapping("/{rateId}")
    public RateResponse update(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID storeId,
            @PathVariable UUID rateId,
            @Valid @RequestBody RateRequest request) {
        return service.update(principal.getUserId(), storeId, rateId, request);
    }

    @DeleteMapping("/{rateId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID storeId,
            @PathVariable UUID rateId) {
        service.deactivate(principal.getUserId(), storeId, rateId);
    }
}
