package ru.vniim.lk.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum OrderStatus {
    RECEIVED("received"),
    IN_PROGRESS("in_progress"),
    DONE("done");

    private final String value;

    OrderStatus(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static OrderStatus fromValue(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Статус не указан");
        }
        for (OrderStatus status : values()) {
            if (status.value.equalsIgnoreCase(raw)) {
                return status;
            }
        }
        // Совместимость со старым localStorage, где новая заявка называлась new.
        if ("new".equalsIgnoreCase(raw)) {
            return RECEIVED;
        }
        throw new IllegalArgumentException("Неизвестный статус заявки: " + raw);
    }
}
