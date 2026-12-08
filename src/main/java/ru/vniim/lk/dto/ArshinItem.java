package ru.vniim.lk.dto;

public record ArshinItem(
        String number,
        String title,
        String notation,
        String manufacturer,
        String mpi,
        String approvedAt,
        boolean isActual,
        String uuid
) {
}
