package ru.university.procurement.service;

import ru.university.procurement.exception.ResourceNotFoundException;
import ru.university.procurement.dto.ProcurementRequestInput;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;

import ru.university.procurement.model.ProcurementRequest;
import ru.university.procurement.model.ProcurementStatus;
import ru.university.procurement.repository.ProcurementRequestRepository;

import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class ProcurementRequestService {

    private final ProcurementRequestRepository requestRepository;

    public ProcurementRequestService(
            ProcurementRequestRepository requestRepository) {
        this.requestRepository = requestRepository;
    }

    @Transactional
    public ProcurementRequest createRequest(ProcurementRequestInput input) {
        ProcurementRequest request = ProcurementRequest.builder()
                .itemDescription(input.itemDescription())
                .quantity(input.quantity())
                .neededBy(input.neededBy())
                .status(ProcurementStatus.OPEN)
                .build();

        ProcurementRequest saved = requestRepository.save(request);
        log.info("Создана заявка на закупку: requestId={}, status={}", saved.getId(), saved.getStatus());
        return saved;
    }

    public List<ProcurementRequest> getAllRequests() {
        return requestRepository.findAll();
    }

    public Optional<ProcurementRequest> getRequestById(Long id) {
        return requestRepository.findById(id);
    }

    public List<ProcurementRequest> getRequestsByStatus(
            ProcurementStatus status) {
        return requestRepository.findByStatus(status);
    }

    @Transactional
    public ProcurementRequest updateRequestStatus(
            Long id, ProcurementStatus status) {

        ProcurementRequest request = requestRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Заявка не найдена"));

        ProcurementStatus previousStatus = request.getStatus();
        request.setStatus(status);

        ProcurementRequest saved = requestRepository.save(request);
        log.info("Изменён статус заявки: requestId={}, previousStatus={}, status={}",
                id, previousStatus, saved.getStatus());
        return saved;
    }

    @Transactional
    public void deleteRequest(Long id) {
        ProcurementRequest request = requestRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Заявка не найдена"));

        requestRepository.delete(request);
    }
}
