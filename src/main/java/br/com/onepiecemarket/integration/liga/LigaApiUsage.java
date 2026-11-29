package br.com.onepiecemarket.integration.liga;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "api_usage", schema = "onepiece_market")
public class LigaApiUsage {

    @Id
    private UUID id;

    @Column(nullable = false, length = 60)
    private String provider;

    @Column(nullable = false, length = 120)
    private String operation;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Column(nullable = false)
    private boolean succeeded;

    @Column(name = "http_status")
    private Integer httpStatus;

    @Column(name = "credits_charged")
    private Integer creditsCharged;

    @Column(name = "credits_remaining")
    private Integer creditsRemaining;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "error_code", length = 100)
    private String errorCode;

    protected LigaApiUsage() {
    }

    public LigaApiUsage(
            String operation,
            Instant requestedAt,
            boolean succeeded,
            Integer httpStatus,
            Integer creditsCharged,
            Integer creditsRemaining,
            long durationMs,
            String errorCode) {
        this.id = UUID.randomUUID();
        this.provider = "REEFAPI_LIGAONEPIECE";
        this.operation = operation;
        this.requestedAt = requestedAt;
        this.succeeded = succeeded;
        this.httpStatus = httpStatus;
        this.creditsCharged = creditsCharged;
        this.creditsRemaining = creditsRemaining;
        this.durationMs = durationMs;
        this.errorCode = errorCode;
    }
}
