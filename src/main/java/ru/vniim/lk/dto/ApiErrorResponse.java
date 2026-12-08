package ru.vniim.lk.dto;

import java.util.List;

public record ApiErrorResponse(
        String code,
        String message,
        String field,
        List<String> details
) {

    public static ApiErrorResponse of(String code, String message) {
        return new ApiErrorResponse(code, message, null, null);
    }

    public static ApiErrorResponse of(String code, String message, String field) {
        return new ApiErrorResponse(code, message, field, null);
    }
}
