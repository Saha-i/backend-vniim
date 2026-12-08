package ru.vniim.lk.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Укажите логин или почту")
        String login,

        @NotBlank(message = "Укажите пароль")
        String password
) {
}
