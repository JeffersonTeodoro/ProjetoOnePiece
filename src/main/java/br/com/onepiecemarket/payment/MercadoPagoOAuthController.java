package br.com.onepiecemarket.payment;

import br.com.onepiecemarket.auth.MarketplaceUserDetails;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class MercadoPagoOAuthController {

    private final MercadoPagoStoreAccountService accountService;

    public MercadoPagoOAuthController(MercadoPagoStoreAccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping("/stores/{storeId}/payments/mercadopago/connect")
    public MercadoPagoStoreAccountService.AuthorizationResponse connect(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID storeId) {
        return accountService.beginConnection(principal.getUserId(), storeId);
    }

    @GetMapping("/payments/mercadopago/oauth/callback")
    @ResponseStatus(HttpStatus.OK)
    public MercadoPagoStoreAccountService.ConnectionResponse callback(
            @RequestParam @NotBlank String code,
            @RequestParam @NotBlank String state) {
        return accountService.completeConnection(code, state);
    }

    @GetMapping("/stores/{storeId}/payments/mercadopago/connection")
    public MercadoPagoStoreAccountService.ConnectionResponse status(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID storeId) {
        return accountService.connectionStatus(principal.getUserId(), storeId);
    }
}
