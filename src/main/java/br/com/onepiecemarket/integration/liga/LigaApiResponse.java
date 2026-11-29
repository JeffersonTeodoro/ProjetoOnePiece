package br.com.onepiecemarket.integration.liga;

import com.fasterxml.jackson.databind.JsonNode;

public record LigaApiResponse(JsonNode data, JsonNode metadata) {
}
