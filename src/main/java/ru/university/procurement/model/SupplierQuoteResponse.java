package ru.university.procurement.model;

import java.math.BigDecimal;

public record SupplierQuoteResponse(
        Long id,
        Long requestId,
        Long supplierId,
        BigDecimal pricePerUnit,
        int leadTimeDays,
        boolean selected
) {
}