package ru.vniim.lk.dto;

import java.util.List;

public record ArshinNotFoundResponse(String code, String message, List<String> suggestions) {
}
