package br.com.onepiecemarket.catalog;

import br.com.onepiecemarket.catalog.CatalogDtos.CardDetails;
import br.com.onepiecemarket.catalog.CatalogDtos.CardSummary;
import br.com.onepiecemarket.pricing.PricingService;
import br.com.onepiecemarket.catalog.CatalogDtos.PriceHistory;
import br.com.onepiecemarket.catalog.CatalogDtos.PriceSummary;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cards")
@Validated
public class CatalogController {

    private final CatalogService catalogService;
    private final PricingService pricingService;

    public CatalogController(CatalogService catalogService, PricingService pricingService) {
        this.catalogService = catalogService;
        this.pricingService = pricingService;
    }

    @GetMapping
    public Page<CardSummary> search(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String character,
            @RequestParam(required = false) String rarity,
            @RequestParam(required = false) String edition,
            @Min(0) @RequestParam(defaultValue = "0") int page,
            @Min(1) @Max(100) @RequestParam(defaultValue = "20") int size) {
        return catalogService.search(
                name, code, character, rarity, edition, PageRequest.of(page, size));
    }

    @GetMapping("/{id}")
    public CardDetails details(@PathVariable UUID id) {
        return catalogService.getDetails(id);
    }

    @GetMapping("/{id}/prices")
    public List<PriceSummary> prices(@PathVariable UUID id) {
        try {
            return catalogService.getDetails(id).latestPrices();
        } catch (PricingService.CatalogItemNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Card not found", exception);
        }
    }

    @GetMapping("/{id}/history")
    public List<PriceHistory> history(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "REFERENCE") String kind) {
        try {
            return pricingService.getCardHistory(id, kind.toUpperCase(java.util.Locale.ROOT));
        } catch (PricingService.CatalogItemNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Card not found", exception);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
    }
}
