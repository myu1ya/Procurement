package ru.university.procurement.dto;

import jakarta.validation.constraints.NotBlank;

public record SupplierRequest(
        @NotBlank(message = "Укажите имя поставщика")
        String name,

        @NotBlank(message = "Укажите контактные данные поставщика")
        String contactInfo) {
}
