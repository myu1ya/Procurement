package ru.university.procurement.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;
import ru.university.procurement.api.SupplierApi;
import ru.university.procurement.dto.CsvImportResult;
import ru.university.procurement.dto.SupplierRequest;
import ru.university.procurement.exception.InvalidFileException;
import ru.university.procurement.exception.ResourceNotFoundException;
import ru.university.procurement.dto.SupplierResponse;
import ru.university.procurement.report.SupplierImportService;
import ru.university.procurement.service.SupplierService;

@RestController
@RequiredArgsConstructor
public class SupplierController implements SupplierApi {
    private final SupplierService supplierService;
    private final SupplierImportService importService;

    @Override
    public List<SupplierResponse> getAllSuppliers(String sortBy) {
        return supplierService.getAllSuppliers(sortBy);
    }

    @Override
    public Page<SupplierResponse> search(String name, Double minReliabilityScore, Pageable pageable) {
        return supplierService.search(name, minReliabilityScore, pageable);
    }

    @Override
    public SupplierResponse getSupplierById(Long id) {
        return supplierService.getSupplierById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Поставщик не найден"));
    }

    @Override
    public SupplierResponse createSupplier(SupplierRequest supplier) {
        return supplierService.createSupplier(supplier);
    }

    @Override
    public SupplierResponse updateSupplier(Long id, SupplierRequest supplier) {
        return supplierService.updateSupplier(id, supplier);
    }

    @Override
    public void deleteSupplier(Long id) {
        supplierService.deleteSupplier(id);
    }

    @Override
    public CsvImportResult importCsv(MultipartFile file) {
        if (file.isEmpty()) {
            throw new InvalidFileException("CSV-файл пуст");
        }
        try {
            return importService.importCsv(file.getInputStream());
        } catch (IOException e) {
            throw new InvalidFileException("Не удалось прочитать CSV-файл");
        }
    }
}
