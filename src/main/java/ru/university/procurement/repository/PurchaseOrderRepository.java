package ru.university.procurement.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ru.university.procurement.model.PurchaseOrder;
import ru.university.procurement.model.PurchaseOrderStatus;

import java.util.List;

public interface PurchaseOrderRepository
        extends JpaRepository<PurchaseOrder, Long> {

    List<PurchaseOrder> findByStatus(PurchaseOrderStatus status);

    boolean existsByAcceptedQuote_Request_Id(Long requestId);

    List<PurchaseOrder>
            findByAcceptedQuote_Supplier_IdAndActualDeliveryDateIsNotNullAndActualTotalPriceIsNotNull(
                    Long supplierId);
}
