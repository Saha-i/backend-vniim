package ru.vniim.lk.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record OrderItemRequest(
        @NotBlank(message = "Укажите наименование СИ")
        @Size(min = 2, max = 200, message = "Наименование СИ — от 2 до 200 символов")
        String name,

        @Size(max = 120, message = "Тип СИ — до 120 символов")
        String type,

        @Size(max = 120, message = "Модификация — до 120 символов")
        String modification,

        String qtySets,

        @NotEmpty(message = "Укажите хотя бы один заводской номер СИ")
        @Size(max = 30, message = "На одну позицию — не больше 30 заводских номеров")
        List<@Size(max = 60, message = "Заводской номер — до 60 символов") String> serials,

        @Pattern(regexp = "poverka|kalibrovka", message = "Неизвестная услуга")
        String service,

        @Size(max = 4, message = "Год выпуска — 4 цифры")
        String year,

        @Pattern(regexp = "^$|^\\d{5}-\\d{2}$", message = "Номер гос. реестра указывается в формате 12345-06")
        String regNumber,

        @Size(max = 40, message = "Область измерений — до 40 символов")
        String areaId,

        @Size(max = 60, message = "Класс точности — до 60 символов")
        String accuracyClass,

        @Size(max = 200, message = "Диапазон — до 200 символов")
        String range,

        @Size(max = 200, message = "Комплектность — до 200 символов")
        String completeness,

        @Pattern(regexp = "^$|primary|periodic", message = "Неизвестный вид поверки")
        String verificationType,

        boolean etalon,

        boolean attested,

        @Pattern(regexp = "^$|pickup|transport|onsite", message = "Неизвестный способ передачи СИ")
        String transferMethod,

        @Valid
        TransportRequest transport,

        @Pattern(regexp = "^$|normal|1|2|4|10", message = "Неизвестная срочность")
        String urgency,

        @Size(max = 200, message = "Изготовитель — до 200 символов")
        String manufacturer,

        @Size(max = 40, message = "МПИ — до 40 символов")
        String mpi
) {
}
