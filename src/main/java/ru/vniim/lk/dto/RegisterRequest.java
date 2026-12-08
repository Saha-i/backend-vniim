package ru.vniim.lk.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Укажите электронную почту")
        @Email(message = "Укажите корректный адрес электронной почты")
        @Size(max = 120, message = "Почта — до 120 символов")
        String email,

        @NotBlank(message = "Укажите пароль")
        @Size(min = 8, max = 72, message = "Пароль должен содержать от 8 до 72 символов")
        String password,

        @NotBlank(message = "Укажите ИНН организации")
        @Pattern(regexp = "^\\d{10}$|^\\d{12}$", message = "ИНН должен содержать 10 или 12 цифр")
        String inn,

        @NotBlank(message = "Укажите телефон")
        String phone,

        @NotBlank(message = "Укажите ФИО представителя")
        @Size(min = 3, max = 120, message = "ФИО представителя — от 3 до 120 символов")
        String personName,

        @NotBlank(message = "Укажите должность представителя")
        @Size(min = 2, max = 120, message = "Должность — от 2 до 120 символов")
        String position,

        @Size(max = 64, message = "Номер МЧД — до 64 символов")
        String mchdNumber,

        String mchdDate,

        @Size(max = 200, message = "Название удостоверяющего центра — до 200 символов")
        String mchdCenter,

        @AssertTrue(message = "Нужно согласие на обработку персональных данных")
        boolean consent
) {
}
