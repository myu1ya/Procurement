package ru.university.procurement.report;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import ru.university.procurement.dto.CsvImportResult;
import ru.university.procurement.dto.CsvImportRowError;
import ru.university.procurement.exception.InvalidFileException;

@Service
@RequiredArgsConstructor
public class SupplierImportService {
    private final SupplierRowImporter importer;

    public CsvImportResult importCsv(InputStream inputStream) {
        List<CsvImportRowError> errors = new ArrayList<>();
        int total = 0;
        int imported = 0;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber == 1 && line.replace("\uFEFF", "").trim().equalsIgnoreCase("name,contactInfo")) {
                    continue;
                }
                if (line.isBlank()) {
                    continue;
                }
                total++;
                try {
                    String[] parts = line.split(",", -1);
                    if (parts.length != 2 || parts[0].isBlank()) {
                        throw new InvalidFileException("Ожидались название поставщика и контактные данные");
                    }
                    importer.importRow(parts[0].trim(), parts[1].trim());
                    imported++;
                } catch (Exception rowException) {
                    errors.add(new CsvImportRowError(lineNumber, line, rowException.getMessage()));
                }
            }
        } catch (IOException e) {
            throw new InvalidFileException("Не удалось прочитать CSV-файл: " + e.getMessage());
        }
        return new CsvImportResult(total, imported, total - imported, errors);
    }
}
