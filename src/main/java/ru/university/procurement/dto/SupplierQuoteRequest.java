package ru.university.procurement.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record SupplierQuoteRequest(
        @NotNull(message = "Укажите поставщика")
        @Positive(message = "ID поставщика должен быть больше нуля")
        Long supplierId,

        @NotNull(message = "Укажите цену за единицу")
        @DecimalMin(value = "0", inclusive = false, message = "Цена за единицу должна быть больше нуля")
        BigDecimal pricePerUnit,

        @PositiveOrZero(message = "Срок поставки не может быть отрицательным")
        int leadTimeDays) {
}
