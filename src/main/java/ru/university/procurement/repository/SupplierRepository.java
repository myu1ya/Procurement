package ru.university.procurement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.university.procurement.model.Supplier;

public interface SupplierRepository
        extends JpaRepository<Supplier, Long>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<Supplier> {
}