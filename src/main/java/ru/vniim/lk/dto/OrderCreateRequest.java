package ru.vniim.lk.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OrderCreateRequest(
        @Pattern(regexp = "poverka|kalibrovka", message = "Неизвестный вид работ")
        String workType,

        @Pattern(regexp = "once|contract|offer", message = "Неизвестный тип запроса")
        String requestType,

        @NotBlank(message = "Укажите контактное лицо")
        @Size(min = 2, max = 120, message = "Контактное лицо — от 2 до 120 символов")
        String contactName,

        @NotBlank(message = "Укажите e-mail для уведомлений")
        @Email(message = "Укажите корректный e-mail")
        @Size(max = 120, message = "E-mail — до 120 символов")
        String contactEmail,

        @NotBlank(message = "Укажите контактный телефон")
        String contactPhone,

        @Size(max = 1000, message = "Комментарий — до 1000 символов")
        String comment,

        @NotEmpty(message = "Добавьте хотя бы одно средство измерений")
        @Size(max = 100, message = "Слишком много позиций в одной заявке")
        List<@Valid OrderItemRequest> items
) {
}
