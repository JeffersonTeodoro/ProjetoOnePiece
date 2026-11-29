package br.com.onepiecemarket.admin;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
public class AuditLogService {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public AuditLogService(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public void record(UUID actorId, String action, String targetType, UUID targetId, Map<String, ?> details) {
        try {
            String json = objectMapper.writeValueAsString(details);
            jdbcTemplate.update(
                    "INSERT INTO onepiece_market.audit_logs "
                            + "(id, actor_user_id, action, target_type, target_id, details) "
                            + "VALUES (?, ?, ?, ?, ?, ?::jsonb)",
                    UUID.randomUUID(), actorId, action, targetType, targetId, json);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize audit details", exception);
        }
    }
}
