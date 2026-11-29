package br.com.onepiecemarket.payment;

import br.com.onepiecemarket.auth.MarketplaceUserDetails;
import br.com.onepiecemarket.payment.PaymentDtos.PaymentRequest;
import br.com.onepiecemarket.payment.PaymentDtos.PaymentResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/orders/{orderId}/payment")
    public PaymentResponse initiate(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID orderId,
            @Valid @RequestBody PaymentRequest request) {
        return paymentService.initiate(principal.getUserId(), orderId, request);
    }

    @PostMapping("/payments/webhooks/{provider}")
    @ResponseStatus(HttpStatus.OK)
    public void webhook(
            @PathVariable String provider,
            @RequestHeader HttpHeaders headers,
            @RequestBody String rawBody) {
        paymentService.acceptWebhook(provider, headers.toSingleValueMap(), rawBody);
    }
}
