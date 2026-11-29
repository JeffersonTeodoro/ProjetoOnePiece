package br.com.onepiecemarket.integration.liga;

import com.fasterxml.jackson.databind.JsonNode;

public interface LigaOnePieceClient {
    JsonNode editions(JsonNode parameters);
    JsonNode search(JsonNode parameters);
    JsonNode card(JsonNode parameters);
    JsonNode buylist(JsonNode parameters);
    JsonNode movers(JsonNode parameters);
    JsonNode store(JsonNode parameters);

    default LigaApiResponse searchWithMetadata(JsonNode parameters) {
        return new LigaApiResponse(search(parameters), null);
    }
}
