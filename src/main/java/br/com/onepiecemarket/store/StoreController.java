package br.com.onepiecemarket.store;

import br.com.onepiecemarket.auth.MarketplaceUserDetails;
import br.com.onepiecemarket.store.StoreDtos.AddMemberRequest;
import br.com.onepiecemarket.store.StoreDtos.CreateStoreRequest;
import br.com.onepiecemarket.store.StoreDtos.MemberListResponse;
import br.com.onepiecemarket.store.StoreDtos.MemberResponse;
import br.com.onepiecemarket.store.StoreDtos.PublicStoreResponse;
import br.com.onepiecemarket.store.StoreDtos.StoreResponse;
import br.com.onepiecemarket.store.StoreDtos.UpdateStoreRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/stores")
@Validated
public class StoreController {

    private final StoreService storeService;

    public StoreController(StoreService storeService) {
        this.storeService = storeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StoreResponse create(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @Valid @RequestBody CreateStoreRequest request) {
        return storeService.createStore(principal.getUserId(), request);
    }

    @GetMapping
    public Page<PublicStoreResponse> listPublic(
            @Min(0) @RequestParam(defaultValue = "0") int page,
            @Min(1) @Max(100) @RequestParam(defaultValue = "20") int size) {
        return storeService.listPublicStores(PageRequest.of(page, size));
    }

    @GetMapping("/me")
    public List<StoreResponse> myStores(@AuthenticationPrincipal MarketplaceUserDetails principal) {
        return storeService.getMyStores(principal.getUserId());
    }

    @GetMapping("/{slug}")
    public PublicStoreResponse getPublic(@PathVariable String slug) {
        return storeService.getPublicStore(slug);
    }

    @PutMapping("/{id}")
    public StoreResponse update(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStoreRequest request) {
        return storeService.updateStore(principal.getUserId(), id, request);
    }

    @GetMapping("/{id}/members")
    public MemberListResponse listMembers(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id) {
        return storeService.listMembers(principal.getUserId(), id);
    }

    @PostMapping("/{id}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public MemberResponse addMember(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody AddMemberRequest request) {
        return storeService.addMember(principal.getUserId(), id, request);
    }

    @DeleteMapping("/{id}/members/{memberId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id,
            @PathVariable UUID memberId) {
        storeService.removeMember(principal.getUserId(), id, memberId);
    }
}
