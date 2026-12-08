package ru.vniim.lk.service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import ru.vniim.lk.exception.ApiException;

public final class ValidationUtils {

    private ValidationUtils() {
    }

    public static String digits(String value) {
        return value == null ? "" : value.replaceAll("\\D", "");
    }

    public static boolean isValidInn(String raw) {
        String inn = digits(raw);
        if (inn.length() == 10) {
            int[] weights = {2, 4, 10, 3, 5, 9, 4, 6, 8};
            int sum = 0;
            for (int i = 0; i < 9; i++) {
                sum += Character.digit(inn.charAt(i), 10) * weights[i];
            }
            return Character.digit(inn.charAt(9), 10) == sum % 11 % 10;
        }
        if (inn.length() == 12) {
            int[] weights1 = {7, 2, 4, 10, 3, 5, 9, 4, 6, 8};
            int[] weights2 = {3, 7, 2, 4, 10, 3, 5, 9, 4, 6, 8};
            int sum1 = 0;
            int sum2 = 0;
            for (int i = 0; i < 10; i++) {
                int digit = Character.digit(inn.charAt(i), 10);
                sum1 += digit * weights1[i];
                sum2 += digit * weights2[i];
            }
            int d11 = sum1 % 11 % 10;
            int d12 = (sum2 + d11 * weights2[10]) % 11 % 10;
            return Character.digit(inn.charAt(10), 10) == d11
                    && Character.digit(inn.charAt(11), 10) == d12;
        }
        return false;
    }

    public static String normalizePhone(String raw) {
        String digits = digits(raw);
        if (digits.length() == 10 && digits.charAt(0) == '9') {
            digits = "7" + digits;
        }
        if (digits.length() == 11 && digits.charAt(0) == '8') {
            digits = "7" + digits.substring(1);
        }
        return digits.length() == 11 && digits.charAt(0) == '7' ? "+" + digits : null;
    }

    public static LocalDate parseDate(String raw, String field, String errorMessage) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            throw ApiException.badRequest(errorMessage, field);
        }
    }
}
