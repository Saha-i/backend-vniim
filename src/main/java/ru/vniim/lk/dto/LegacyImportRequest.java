package ru.vniim.lk.dto;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import ru.vniim.lk.dto.OrderItemRequest;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LegacyImportRequest(
        List<LegacyOrder> orders,
        List<LegacyTicket> support
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LegacyOrder(
            String customerEmail,
            String number,
            Instant createdAt,
            String workType,
            String requestType,
            String contactName,
            String contactEmail,
            String contactPhone,
            String comment,
            String status,
            List<OrderItemRequest> items
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LegacyTicket(
            String customerEmail,
            String subject,
            String message,
            String status,
            Instant createdAt
    ) {
    }
}
