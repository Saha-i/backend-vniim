package ru.vniim.lk.dto;

import java.time.Instant;

public record PowerFileResponse(String name, Long size, Instant savedAt) {
}
