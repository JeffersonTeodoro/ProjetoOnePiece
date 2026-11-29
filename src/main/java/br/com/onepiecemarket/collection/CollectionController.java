package br.com.onepiecemarket.collection;

import br.com.onepiecemarket.auth.MarketplaceUserDetails;
import br.com.onepiecemarket.collection.CollectionDtos.CategoryRequest;
import br.com.onepiecemarket.collection.CollectionDtos.CategoryResponse;
import br.com.onepiecemarket.collection.CollectionDtos.CollectionItemRequest;
import br.com.onepiecemarket.collection.CollectionDtos.CollectionItemResponse;
import br.com.onepiecemarket.collection.CollectionDtos.CollectionSummary;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/collections/me")
@Validated
public class CollectionController {

    private final CollectionService collectionService;

    public CollectionController(CollectionService collectionService) {
        this.collectionService = collectionService;
    }

    @GetMapping
    public CollectionSummary summary(@AuthenticationPrincipal MarketplaceUserDetails principal) {
        return collectionService.getMyCollectionSummary(principal.getUserId());
    }

    @GetMapping("/items")
    public Page<CollectionItemResponse> items(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String edition,
            @RequestParam(required = false) String rarity,
            @RequestParam(required = false) String character,
            @RequestParam(required = false) Boolean favorite,
            @Min(0) @RequestParam(defaultValue = "0") int page,
            @Min(1) @Max(100) @RequestParam(defaultValue = "20") int size) {
        return collectionService.listItems(
                principal.getUserId(), name, edition, rarity, character, favorite, PageRequest.of(page, size));
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    public CollectionItemResponse addItem(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @Valid @RequestBody CollectionItemRequest request) {
        return collectionService.addItem(principal.getUserId(), request);
    }

    @PutMapping("/items/{itemId}")
    public CollectionItemResponse updateItem(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID itemId,
            @Valid @RequestBody CollectionItemRequest request) {
        return collectionService.updateItem(principal.getUserId(), itemId, request);
    }

    @DeleteMapping("/items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID itemId) {
        collectionService.removeItem(principal.getUserId(), itemId);
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories(@AuthenticationPrincipal MarketplaceUserDetails principal) {
        return collectionService.getCategories(principal.getUserId());
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse addCategory(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @Valid @RequestBody CategoryRequest request) {
        return collectionService.addCategory(principal.getUserId(), request);
    }

    @GetMapping("/history")
    public CollectionService.CollectionHistoryResponse history(
            @AuthenticationPrincipal MarketplaceUserDetails principal) {
        return collectionService.getHistory(principal.getUserId());
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportCsv(@AuthenticationPrincipal MarketplaceUserDetails principal) {
        byte[] content = collectionService.exportCsv(principal.getUserId())
                .getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"one-piece-collection.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(content);
    }
}
