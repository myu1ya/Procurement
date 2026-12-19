package ru.university.procurement.dto;

import java.time.LocalDateTime;

public record ReportRequestedEvent(String reportId, LocalDateTime requestedAt) {
}