package ru.vniim.lk.dto;

import java.util.List;

public record LegacyImportResult(
        int importedOrders,
        int skippedOrders,
        int importedTickets,
        int skippedTickets,
        List<String> messages
) {
}
