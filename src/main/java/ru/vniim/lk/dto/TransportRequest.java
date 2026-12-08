package ru.vniim.lk.dto;

import jakarta.validation.constraints.Size;

public record TransportRequest(
        @Size(max = 200, message = "Транспортная компания — до 200 символов")
        String company,

        String deliveryDate,

        String pickupDate,

        @Size(max = 100, message = "Идентификатор ЭДО — до 100 символов")
        String edoId
) {
}
