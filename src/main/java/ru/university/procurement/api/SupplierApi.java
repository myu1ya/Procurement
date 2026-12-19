package ru.university.procurement.api;

import org.springframework.security.access.prepost.PreAuthorize;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import org.springdoc.core.annotations.ParameterObject;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ru.university.procurement.dto.CsvImportResult;
import ru.university.procurement.dto.SupplierRequest;
import ru.university.procurement.dto.SupplierResponse;

@Tag(name = "Suppliers", description = "Справочник поставщиков")
@RequestMapping("/api/suppliers")
public interface SupplierApi {

    @Operation(summary = "Список поставщиков, в том числе по рейтингу")
    @PreAuthorize("hasAuthority('SUPPLIER:READ')")
    @GetMapping
    List<SupplierResponse> getAllSuppliers(@RequestParam(required = false) String sortBy);

    @Operation(summary = "Поиск поставщиков по имени и минимальному рейтингу")
    @PreAuthorize("hasAuthority('SUPPLIER:READ')")
    @GetMapping("/search")
    Page<SupplierResponse> search(@RequestParam(required = false) String name,
                          @RequestParam(required = false) Double minReliabilityScore, @ParameterObject Pageable pageable);

    @PreAuthorize("hasAuthority('SUPPLIER:READ')")
    @GetMapping("/{id}")
    SupplierResponse getSupplierById(@PathVariable Long id);

    @PreAuthorize("hasAuthority('SUPPLIER:WRITE')")
    @PostMapping
    SupplierResponse createSupplier(@RequestBody @Valid SupplierRequest supplier);

    @PreAuthorize("hasAuthority('SUPPLIER:WRITE')")
    @PutMapping("/{id}")
    SupplierResponse updateSupplier(@PathVariable Long id, @RequestBody @Valid SupplierRequest supplier);

    @PreAuthorize("hasAuthority('SUPPLIER:DELETE')")
    @DeleteMapping("/{id}")
    void deleteSupplier(@PathVariable Long id);

    @Operation(summary = "Импорт поставщиков из CSV с колонками name,contactInfo")
    @PreAuthorize("hasAuthority('SUPPLIER:WRITE')")
    @PostMapping(value = "/import", consumes = "multipart/form-data")
    CsvImportResult importCsv(@RequestPart("file") MultipartFile file);
}
