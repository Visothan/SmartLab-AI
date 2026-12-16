package com.smartlab.business.dto;

import java.util.List;

public final class CsvDtos {
    private CsvDtos() {}

    public record CsvRowError(
            int rowNumber,
            String identifier,
            String errorMessage
    ) {}

    public record CsvImportResultDto(
            String entityType,
            int totalRows,
            int successCount,
            int failedCount,
            List<CsvRowError> errors
    ) {}
}
