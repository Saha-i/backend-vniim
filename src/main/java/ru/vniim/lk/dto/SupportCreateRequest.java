package ru.vniim.lk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SupportCreateRequest {

    @NotBlank(message = "Укажите тему обращения")
    @Size(min = 3, max = 120, message = "Тема — от 3 до 120 символов")
    private String subject;

    @NotBlank(message = "Опишите проблему")
    @Size(min = 10, max = 2000, message = "Сообщение — от 10 до 2000 символов")
    private String message;

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
