package ru.university.procurement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.university.procurement.model.SupplierQuote;

import java.util.List;

public interface SupplierQuoteRepository
        extends JpaRepository<SupplierQuote, Long> {

    List<SupplierQuote> findByRequest_Id(Long requestId);

    List<SupplierQuote> findBySupplier_Id(Long supplierId);
}