package ru.vniim.lk.entity;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Храним перечень заводских номеров одной строкой: схема одинакова для H2 и PostgreSQL,
 * отдельная таблица для демо-проекта избыточна.
 */
@Converter
public class StringListConverter implements AttributeConverter<List<String>, String> {

    private static final String SEPARATOR = "\n";

    @Override
    public String convertToDatabaseColumn(List<String> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return "";
        }
        return String.join(SEPARATOR, attribute);
    }

    @Override
    public List<String> convertToEntityAttribute(String dbData) {
        List<String> result = new ArrayList<>();
        if (dbData == null || dbData.isBlank()) {
            return result;
        }
        for (String value : dbData.split(SEPARATOR)) {
            if (!value.isBlank()) {
                result.add(value);
            }
        }
        return result;
    }
}
