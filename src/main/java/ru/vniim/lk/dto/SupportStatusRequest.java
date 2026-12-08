package ru.vniim.lk.dto;

import jakarta.validation.constraints.NotNull;

import ru.vniim.lk.entity.SupportStatus;

public record SupportStatusRequest(
        @NotNull(message = "Укажите статус обращения")
        SupportStatus status
) {
}
