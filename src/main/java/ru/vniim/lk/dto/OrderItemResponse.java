package ru.vniim.lk.dto;

import java.math.BigDecimal;
import java.util.List;

public record OrderItemResponse(
        Long id,
        String name,
        String type,
        String modification,
        Integer qtySets,
        Integer qty,
        List<String> serials,
        String service,
        BigDecimal unitPrice,
        BigDecimal total,
        String year,
        String regNumber,
        String areaId,
        String accuracyClass,
        String range,
        String completeness,
        String verificationType,
        boolean etalon,
        boolean attested,
        String transferMethod,
        TransportResponse transport,
        String urgency,
        String manufacturer,
        String mpi
) {
}
