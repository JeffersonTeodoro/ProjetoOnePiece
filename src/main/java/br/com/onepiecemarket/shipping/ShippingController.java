package br.com.onepiecemarket.shipping;

import br.com.onepiecemarket.auth.MarketplaceUserDetails;
import br.com.onepiecemarket.shipping.ShipmentDtos.ShipmentResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class ShippingController {

    private final ShippingService shippingService;

    public ShippingController(ShippingService shippingService) {
        this.shippingService = shippingService;
    }

    @PostMapping("/api/v1/seller/orders/{sellerOrderId}/shipment")
    public ShipmentResponse createLabel(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID sellerOrderId) {
        return shippingService.createLabel(principal.getUserId(), sellerOrderId);
    }

    @GetMapping("/api/v1/orders/{orderId}/shipment")
    public java.util.List<ShipmentResponse> getShipment(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID orderId) {
        return shippingService.getForBuyer(principal.getUserId(), orderId);
    }

    @PostMapping("/api/v1/shipping/webhooks/{provider}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void webhook(
            @PathVariable String provider,
            @RequestHeader HttpHeaders headers,
            @RequestBody String rawBody) {
        shippingService.acceptWebhook(provider, headers.toSingleValueMap(), rawBody);
    }
}
