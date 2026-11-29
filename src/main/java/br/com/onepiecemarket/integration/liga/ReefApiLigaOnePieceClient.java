package br.com.onepiecemarket.integration.liga;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class ReefApiLigaOnePieceClient implements LigaOnePieceClient {

    private static final String PROVIDER = "REEFAPI_LIGAONEPIECE";
    private static final int MAX_REQUESTS_PER_WINDOW = 30;
    private static final Duration WINDOW = Duration.ofSeconds(3);

    private final RestClient restClient;
    private final String apiKey;
    private final LigaApiUsageRepository usageRepository;
    private final ConcurrentMap<String, ArrayDeque<Instant>> requestTimes = new ConcurrentHashMap<>();

    public ReefApiLigaOnePieceClient(
            RestClient.Builder builder,
            LigaOnePieceProperties properties,
            LigaApiUsageRepository usageRepository) {
        this.restClient = builder
                .baseUrl("https://api.reefapi.com/ligaonepiece/v1")
                .defaultHeader("x-api-key", properties.apiKey())
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
        this.apiKey = properties.apiKey();
        this.usageRepository = usageRepository;
    }

    @Override
    public JsonNode editions(JsonNode parameters) {
        return post("editions", parameters);
    }

    @Override
    public JsonNode search(JsonNode parameters) {
        return post("search", parameters);
    }

    @Override
    public LigaApiResponse searchWithMetadata(JsonNode parameters) {
        JsonNode envelope = postEnvelope("search", parameters);
        return new LigaApiResponse(envelope.path("data"), envelope.path("meta"));
    }

    @Override
    public JsonNode card(JsonNode parameters) {
        return post("card", parameters);
    }

    @Override
    public JsonNode buylist(JsonNode parameters) {
        return post("buylist", parameters);
    }

    @Override
    public JsonNode movers(JsonNode parameters) {
        return post("movers", parameters);
    }

    @Override
    public JsonNode store(JsonNode parameters) {
        return post("store", parameters);
    }

    private JsonNode post(String operation, JsonNode parameters) {
        return postEnvelope(operation, parameters).path("data");
    }

    private JsonNode postEnvelope(String operation, JsonNode parameters) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("ReefAPI key is not configured");
        }
        awaitRateLimit(operation);
        Instant requestedAt = Instant.now();
        long startNanos = System.nanoTime();
        int status = 200;
        int chargedCredits = 0;
        Integer remainingCredits = null;
        String errorCode = null;
        try {
            JsonNode envelope = executeWithRetry(operation, parameters);
            JsonNode meta = envelope.path("meta");
            chargedCredits = meta.path("charged_credits").asInt(meta.path("credits").asInt(0));
            remainingCredits = meta.hasNonNull("credits_remaining")
                    ? meta.path("credits_remaining").asInt()
                    : null;
            usageRepository.save(new LigaApiUsage(
                    operation,
                    requestedAt,
                    true,
                    status,
                    chargedCredits,
                    remainingCredits,
                    elapsedMillis(startNanos),
                    null));
            return envelope;
        } catch (LigaOnePieceException exception) {
            errorCode = exception.getErrorCode();
            status = exception.getErrorCode() == null ? 502 : parseStatus(exception.getErrorCode());
            usageRepository.save(new LigaApiUsage(
                    operation, requestedAt, false, status, chargedCredits, remainingCredits,
                    elapsedMillis(startNanos), errorCode));
            throw exception;
        } catch (ResourceAccessException exception) {
            usageRepository.save(new LigaApiUsage(
                    operation, requestedAt, false, null, chargedCredits, remainingCredits,
                    elapsedMillis(startNanos), "NETWORK_ERROR"));
            throw new LigaOnePieceException("NETWORK_ERROR", "LigaOnePiece API is unavailable", true);
        }
    }

    private JsonNode executeWithRetry(String operation, JsonNode parameters) {
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                JsonNode envelope = restClient.post()
                        .uri("/{operation}", operation)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(parameters)
                        .retrieve()
                        .body(JsonNode.class);
                if (envelope == null || !envelope.path("ok").asBoolean(false)) {
                    JsonNode error = envelope == null ? null : envelope.path("error");
                    String code = error == null ? "INVALID_RESPONSE" : error.path("code").asText("INVALID_RESPONSE");
                    String message = error == null ? "LigaOnePiece returned an empty response"
                            : error.path("message").asText("LigaOnePiece request failed");
                    boolean retryable = error != null && error.path("retryable").asBoolean(false);
                    if (retryable && attempt == 0) {
                        pauseBeforeRetry();
                        continue;
                    }
                    throw new LigaOnePieceException(code, safeMessage(message), retryable);
                }
                return envelope;
            } catch (HttpClientErrorException.TooManyRequests exception) {
                if (attempt == 0) {
                    pauseBeforeRetry();
                    continue;
                }
                throw new LigaOnePieceException("RATE_LIMITED", "LigaOnePiece rate limit reached", true);
            } catch (HttpClientErrorException.Unauthorized exception) {
                throw new LigaOnePieceException("AUTH_FAILED", "LigaOnePiece authentication failed", false);
            } catch (RestClientResponseException exception) {
                if (exception.getStatusCode().is5xxServerError() && attempt == 0) {
                    pauseBeforeRetry();
                    continue;
                }
                throw new LigaOnePieceException(
                        "HTTP_" + exception.getStatusCode().value(),
                        "LigaOnePiece returned an HTTP error",
                        exception.getStatusCode().is5xxServerError());
            }
        }
        throw new LigaOnePieceException("UPSTREAM_TIMEOUT", "LigaOnePiece request timed out", true);
    }

    private void awaitRateLimit(String operation) {
        ArrayDeque<Instant> requests = requestTimes.computeIfAbsent(operation, ignored -> new ArrayDeque<>());
        synchronized (requests) {
            Instant now = Instant.now();
            while (!requests.isEmpty() && requests.peekFirst().isBefore(now.minus(WINDOW))) {
                requests.removeFirst();
            }
            if (requests.size() >= MAX_REQUESTS_PER_WINDOW) {
                long waitMillis = Math.max(1, Duration.between(now, requests.peekFirst().plus(WINDOW)).toMillis());
                try {
                    requests.wait(waitMillis);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new LigaOnePieceException("INTERRUPTED", "Rate-limit wait interrupted", true);
                }
                awaitRateLimit(operation);
                return;
            }
            requests.addLast(now);
        }
    }

    private static void pauseBeforeRetry() {
        try {
            Thread.sleep(250);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new LigaOnePieceException("INTERRUPTED", "Retry interrupted", true);
        }
    }

    private static long elapsedMillis(long startNanos) {
        return Duration.ofNanos(System.nanoTime() - startNanos).toMillis();
    }

    private static int parseStatus(String errorCode) {
        return switch (errorCode) {
            case "AUTH_FAILED" -> 401;
            case "QUOTA_EXCEEDED" -> 402;
            case "RATE_LIMITED" -> 429;
            case "DISABLED" -> 503;
            case "UPSTREAM_TIMEOUT" -> 504;
            case "NOT_FOUND" -> 404;
            default -> 502;
        };
    }

    private static String safeMessage(String message) {
        return message.length() > 300 ? message.substring(0, 300) : message;
    }
}
