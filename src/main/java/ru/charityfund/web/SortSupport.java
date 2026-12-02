package ru.charityfund.web;

import org.springframework.data.domain.Sort;

import java.util.Set;

public final class SortSupport {
    private SortSupport() {
    }

    public static Sort of(String field, String direction, Set<String> allowedFields, String defaultField) {
        String safeField = allowedFields.contains(field) ? field : defaultField;
        Sort.Direction safeDirection = "desc".equalsIgnoreCase(direction)
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;
        return Sort.by(safeDirection, safeField);
    }
}
