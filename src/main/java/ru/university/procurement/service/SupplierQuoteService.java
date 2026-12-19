package ru.university.procurement.service;

import ru.university.procurement.exception.ResourceNotFoundException;
import ru.university.procurement.dto.SupplierQuoteRequest;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;

import ru.university.procurement.model.ProcurementRequest;
import ru.university.procurement.model.Supplier;
import ru.university.procurement.model.SupplierQuote;
import ru.university.procurement.model.SupplierQuoteResponse;
import ru.university.procurement.repository.ProcurementRequestRepository;
import ru.university.procurement.repository.SupplierQuoteRepository;
import ru.university.procurement.repository.SupplierRepository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Slf4j
public class SupplierQuoteService {

    private final SupplierQuoteRepository quoteRepository;
    private final ProcurementRequestRepository requestRepository;
    private final SupplierRepository supplierRepository;

    public SupplierQuoteService(
            SupplierQuoteRepository quoteRepository,
            ProcurementRequestRepository requestRepository,
            SupplierRepository supplierRepository) {

        this.quoteRepository = quoteRepository;
        this.requestRepository = requestRepository;
        this.supplierRepository = supplierRepository;
    }

    @Transactional
    public SupplierQuote createQuote(
            Long requestId, SupplierQuoteRequest input) {

        ProcurementRequest request = requestRepository.findById(requestId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Заявка не найдена"));

        Long supplierId = input.supplierId();
        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Поставщик не найден"));

        SupplierQuote quote = SupplierQuote.builder()
                .request(request)
                .supplier(supplier)
                .pricePerUnit(input.pricePerUnit())
                .leadTimeDays(input.leadTimeDays())
                .build();

        SupplierQuote saved = quoteRepository.save(quote);
        log.info("Добавлено предложение: quoteId={}, requestId={}, supplierId={}",
                saved.getId(), requestId, supplierId);
        return saved;
    }

    public List<SupplierQuote> getAllQuotes() {
        return quoteRepository.findAll();
    }

    public Optional<SupplierQuote> getQuoteById(Long id) {
        return quoteRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<SupplierQuoteResponse> getQuotesByRequest(Long requestId) {
        return quoteRepository.findByRequest_Id(requestId)
                .stream()
                .map(quote -> new SupplierQuoteResponse(
                        quote.getId(),
                        quote.getRequest().getId(),
                        quote.getSupplier().getId(),
                        quote.getPricePerUnit(),
                        quote.getLeadTimeDays(),
                        quote.isSelected()
                ))
                .collect(Collectors.toList());
    }

    public List<SupplierQuote> getQuotesBySupplier(Long supplierId) {
        return quoteRepository.findBySupplier_Id(supplierId);
    }

    @Transactional
    public void deleteQuote(Long id) {
        SupplierQuote quote = quoteRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Предложение поставщика не найдено"));

        quoteRepository.delete(quote);
    }
}
