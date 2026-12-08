package ru.vniim.lk.service;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.stereotype.Service;

/**
 * Стоимость работ за одно СИ. Значения совпадают с PRICE_LIST в data.js
 * (демонстрационный прайс — 10 000 ₽ за СИ).
 */
@Service
public class PriceService {

    private static final BigDecimal DEFAULT_PRICE = new BigDecimal("10000.00");

    private final Map<String, BigDecimal> byAreaAndService = Map.of();

    public BigDecimal unitPrice(String areaId, String service) {
        String key = (areaId == null ? "" : areaId) + ":" + ("kalibrovka".equals(service) ? "kalibrovka" : "poverka");
        return byAreaAndService.getOrDefault(key, DEFAULT_PRICE);
    }
}
