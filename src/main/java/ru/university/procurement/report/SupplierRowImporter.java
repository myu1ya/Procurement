package ru.university.procurement.report;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import ru.university.procurement.dto.SupplierRequest;
import ru.university.procurement.service.SupplierService;

@Component
@RequiredArgsConstructor
public class SupplierRowImporter {
    private final SupplierService supplierService;

    public void importRow(String name, String contactInfo) {
        supplierService.createSupplier(new SupplierRequest(name, contactInfo));
    }
}
