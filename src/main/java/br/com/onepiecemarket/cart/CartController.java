package br.com.onepiecemarket.cart;

import br.com.onepiecemarket.auth.MarketplaceUserDetails;
import br.com.onepiecemarket.cart.CartDtos.AddCartItemRequest;
import br.com.onepiecemarket.cart.CartDtos.CartResponse;
import br.com.onepiecemarket.cart.CartDtos.UpdateCartItemRequest;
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

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public CartResponse getCart(@AuthenticationPrincipal MarketplaceUserDetails principal) {
        return cartService.getCart(principal.getUserId());
    }

    @PostMapping("/items")
    public CartResponse addItem(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @Valid @RequestBody AddCartItemRequest request) {
        return cartService.addItem(principal.getUserId(), request);
    }

    @PutMapping("/items/{id}")
    public CartResponse updateItem(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCartItemRequest request) {
        return cartService.updateItem(principal.getUserId(), id, request);
    }

    @DeleteMapping("/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id) {
        cartService.removeItem(principal.getUserId(), id);
    }
}
