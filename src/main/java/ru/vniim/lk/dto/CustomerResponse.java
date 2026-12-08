package ru.vniim.lk.dto;

import java.time.LocalDate;

public record CustomerResponse(
        String name,
        String fullName,
        String kind,
        String inn,
        String kpp,
        String ogrn,
        String address,
        String personName,
        String position,
        String mchdNumber,
        LocalDate mchdDate,
        String mchdCenter
) {
}
