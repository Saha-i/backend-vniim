package ru.vniim.lk.dto;

import jakarta.validation.constraints.NotNull;

import ru.vniim.lk.entity.OrderStatus;

public record OrderStatusRequest(
        @NotNull(message = "Укажите статус заявки")
        OrderStatus status
) {
}
