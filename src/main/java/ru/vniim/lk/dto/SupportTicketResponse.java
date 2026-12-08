package ru.vniim.lk.dto;

import java.time.Instant;
import java.util.List;

public record SupportTicketResponse(
        Long id,
        String number,
        String subject,
        String message,
        String status,
        Instant createdAt,
        Instant updatedAt,
        Instant statusAt,
        CustomerResponse customer,
        String contactName,
        String contactEmail,
        String contactPhone,
        List<AttachmentResponse> files
) {
}
