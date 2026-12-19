package ru.university.procurement.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ru.university.procurement.dto.ProcurementRequestInput;
import ru.university.procurement.dto.SupplierQuoteRequest;
import ru.university.procurement.exception.ResourceNotFoundException;

import org.springframework.web.bind.annotation.*;

import ru.university.procurement.model.ProcurementRequest;
import ru.university.procurement.model.ProcurementStatus;
import ru.university.procurement.model.PurchaseOrder;
import ru.university.procurement.service.ProcurementRequestService;
import ru.university.procurement.model.SupplierQuote;
import ru.university.procurement.service.SupplierQuoteService;
import ru.university.procurement.service.PurchaseOrderService;

import java.util.List;

@RestController
@RequestMapping("/api/procurement-requests")
@RequiredArgsConstructor
public class ProcurementRequestController {

    private final SupplierQuoteService quoteService;
    private final ProcurementRequestService requestService;

    private final PurchaseOrderService purchaseOrderService;

    @PreAuthorize("hasAuthority('PROCUREMENT:WRITE')")
    @PostMapping("/{id}/quotes")
    public SupplierQuote createQuote(@PathVariable Long id, @RequestBody @Valid SupplierQuoteRequest quote) {
        return quoteService.createQuote(id, quote);
    }

    @PreAuthorize("hasAuthority('PROCUREMENT:READ')")
    @GetMapping("/{id}")
    public ProcurementRequest getRequestById(@PathVariable Long id) {
        return requestService.getRequestById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Заявка не найдена"));
    }

    @PreAuthorize("hasAuthority('PROCUREMENT:WRITE')")
    @PostMapping
    public ProcurementRequest createRequest(
            @RequestBody @Valid ProcurementRequestInput request) {
        return requestService.createRequest(request);
    }

    @PreAuthorize("hasAuthority('PROCUREMENT:READ')")
    @GetMapping
    public List<ProcurementRequest> getAllRequests(
            @RequestParam(required = false) ProcurementStatus status) {

        if (status != null) {
            return requestService.getRequestsByStatus(status);
        }

        return requestService.getAllRequests();
    }

    @PreAuthorize("hasAuthority('PROCUREMENT:APPROVE')")
    @PutMapping("/{id}/status")
    public ProcurementRequest updateRequestStatus(
            @PathVariable Long id,
            @RequestParam ProcurementStatus status) {
        return requestService.updateRequestStatus(id, status);
    }

    @PreAuthorize("hasAuthority('PROCUREMENT:APPROVE')")
    @PutMapping("/{id}/select-quote/{quoteId}")
    public PurchaseOrder selectQuote(
            @PathVariable Long id,
            @PathVariable Long quoteId) {
        return purchaseOrderService.createOrderFromQuote(id, quoteId);
    }

    @PreAuthorize("hasAuthority('PROCUREMENT:DELETE')")
    @DeleteMapping("/{id}")
    public void deleteRequest(@PathVariable Long id) {
        requestService.deleteRequest(id);
    }
}
