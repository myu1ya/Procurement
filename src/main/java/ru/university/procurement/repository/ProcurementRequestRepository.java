package ru.university.procurement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import ru.university.procurement.model.ProcurementRequest;
import ru.university.procurement.model.ProcurementStatus;

import java.util.List;
import java.util.Optional;

public interface ProcurementRequestRepository
        extends JpaRepository<ProcurementRequest, Long> {

    List<ProcurementRequest> findByStatus(ProcurementStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ProcurementRequest> findOneById(Long id);
}
