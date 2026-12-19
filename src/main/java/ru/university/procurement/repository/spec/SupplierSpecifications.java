package ru.university.procurement.repository.spec;

import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import ru.university.procurement.model.Supplier;

public class SupplierSpecifications {
    public static Specification<Supplier> nameContains(String name) {
        return (root, query, cb) -> name == null || name.isBlank()
                ? cb.conjunction()
                : cb.like(cb.lower(root.get("name")), "%" + name.trim().toLowerCase(Locale.ROOT) + "%");
    }

    public static Specification<Supplier> minReliabilityScore(Double score) {
        return (root, query, cb) -> score == null
                ? cb.conjunction()
                : cb.greaterThanOrEqualTo(root.get("reliabilityScore"), score);
    }
}