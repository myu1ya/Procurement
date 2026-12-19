package ru.university.procurement.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import ru.university.procurement.exception.ResourceNotFoundException;

import org.springframework.web.bind.annotation.*;

import ru.university.procurement.model.SupplierQuote;
import ru.university.procurement.model.SupplierQuoteResponse;
import ru.university.procurement.service.SupplierQuoteService;

import java.util.List;

@RestController
@RequestMapping("/api/supplier-quotes")
public class SupplierQuoteController {

    private final SupplierQuoteService quoteService;

    public SupplierQuoteController(SupplierQuoteService quoteService) {
        this.quoteService = quoteService;
    }

    @PreAuthorize("hasAuthority('PROCUREMENT:READ')")
    @GetMapping
    public List<SupplierQuote> getAllQuotes() {
        return quoteService.getAllQuotes();
    }

    @PreAuthorize("hasAuthority('PROCUREMENT:READ')")
    @GetMapping("/{id}")
    public SupplierQuote getQuoteById(@PathVariable Long id) {
        return quoteService.getQuoteById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Предложение поставщика не найдено"));
    }

    @PreAuthorize("hasAuthority('PROCUREMENT:READ')")
    @GetMapping("/by-request/{requestId}")
    public List<SupplierQuoteResponse> getQuotesByRequest(
            @PathVariable Long requestId) {
        return quoteService.getQuotesByRequest(requestId);
    }

    @PreAuthorize("hasAuthority('PROCUREMENT:READ')")
    @GetMapping("/by-supplier/{supplierId}")
    public List<SupplierQuote> getQuotesBySupplier(
            @PathVariable Long supplierId) {
        return quoteService.getQuotesBySupplier(supplierId);
    }

    @PreAuthorize("hasAuthority('PROCUREMENT:DELETE')")
    @DeleteMapping("/{id}")
    public void deleteQuote(@PathVariable Long id) {
        quoteService.deleteQuote(id);
    }
}
