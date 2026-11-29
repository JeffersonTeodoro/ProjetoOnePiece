package br.com.onepiecemarket.integration.liga;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

@Service
public class LigaOnePieceService {

    private final LigaOnePieceClient client;
    private final LigaOnePieceCatalogImporter importer;
    private final ObjectMapper objectMapper;

    public LigaOnePieceService(
            org.springframework.beans.factory.ObjectProvider<LigaOnePieceClient> clientProvider,
            LigaOnePieceCatalogImporter importer,
            ObjectMapper objectMapper) {
        this.client = clientProvider.getIfAvailable();
        this.importer = importer;
        this.objectMapper = objectMapper;
    }

    public int syncEditions() {
        JsonNode data = client().editions(objectMapper.valueToTree(Map.of()));
        return importer.importEditions(data);
    }

    public int syncEditionCards(String editionCode, int page, int limit) {
        if (editionCode == null || editionCode.isBlank()) {
            throw new IllegalArgumentException("Edition code is required");
        }
        if (page < 1 || limit < 1 || limit > 40) {
            throw new IllegalArgumentException("Page must be positive and limit must be between 1 and 40");
        }
        JsonNode parameters = objectMapper.valueToTree(Map.of(
                "edition", editionCode.trim(),
                "page", page,
                "limit", limit));
        LigaApiResponse response = client().searchWithMetadata(parameters);
        String fetchedAt = response.metadata() == null
                ? null
                : response.metadata().path("fetched_at").asText(null);
        Instant observedAt = fetchedAt == null ? Instant.now() : Instant.parse(fetchedAt);
        return importer.importSearchResults(response.data(), observedAt);
    }

    public JsonNode search(String query, String edition, int page, int limit) {
        if ((query == null || query.isBlank()) && (edition == null || edition.isBlank())) {
            throw new IllegalArgumentException("Query or edition is required");
        }
        if (page < 1 || limit < 1 || limit > 40) {
            throw new IllegalArgumentException("Page must be positive and limit must be between 1 and 40");
        }
        var params = objectMapper.createObjectNode();
        if (query != null && !query.isBlank()) {
            params.put("query", query.trim());
        }
        if (edition != null && !edition.isBlank()) {
            params.put("edition", edition.trim());
        }
        params.put("page", page);
        params.put("limit", limit);
        return client().search(params);
    }

    public JsonNode card(String card, String edition, String number) {
        var params = objectMapper.createObjectNode();
        if (card != null && !card.isBlank()) {
            params.put("card", card.trim());
        }
        if (edition != null && !edition.isBlank()) {
            params.put("edition", edition.trim());
        }
        if (number != null && !number.isBlank()) {
            params.put("number", number.trim());
        }
        if (params.isEmpty()) {
            throw new IllegalArgumentException("Card or edition and number are required");
        }
        return client().card(params);
    }

    private LigaOnePieceClient client() {
        if (client == null) {
            throw new IllegalStateException("LigaOnePiece integration is not configured");
        }
        return client;
    }
}
