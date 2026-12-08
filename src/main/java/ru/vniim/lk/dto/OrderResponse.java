package ru.vniim.lk.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        String number,
        String workType,
        String requestType,
        String contactName,
        String contactEmail,
        String contactPhone,
        String comment,
        String status,
        Instant createdAt,
        Instant updatedAt,
        Instant statusAt,
        CustomerResponse customer,
        List<OrderItemResponse> items,
        int itemsCount,
        int siCount,
        BigDecimal total
) {
}
