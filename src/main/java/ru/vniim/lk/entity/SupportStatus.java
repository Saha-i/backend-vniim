package ru.vniim.lk.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum SupportStatus {
    NEW("new"),
    CLOSED("closed");

    private final String value;

    SupportStatus(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static SupportStatus fromValue(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Статус не указан");
        }
        for (SupportStatus status : values()) {
            if (status.value.equalsIgnoreCase(raw)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Неизвестный статус обращения: " + raw);
    }
}
