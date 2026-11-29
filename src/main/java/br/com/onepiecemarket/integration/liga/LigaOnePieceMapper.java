package br.com.onepiecemarket.integration.liga;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

@Component
public class LigaOnePieceMapper {

    public String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull() || value.isContainerNode()) {
            return null;
        }
        String text = value.asText();
        return text.isBlank() ? null : text;
    }

    public BigDecimal amount(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull() || value.isContainerNode()) {
            return null;
        }
        try {
            BigDecimal amount = value.isNumber()
                    ? value.decimalValue()
                    : new BigDecimal(value.asText());
            return amount.signum() < 0 ? null : amount.setScale(2, java.math.RoundingMode.HALF_UP);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    public LocalDate date(JsonNode node, String field) {
        String value = text(node, field);
        if (value == null) {
            return null;
        }
        try {
            return LocalDate.parse(value.substring(0, Math.min(10, value.length())));
        } catch (RuntimeException exception) {
            return null;
        }
    }

    public JsonNode array(JsonNode node, String field) {
        JsonNode result = node.path(field);
        return result.isArray() ? result : JsonNodeFactory.instance.arrayNode();
    }
}
