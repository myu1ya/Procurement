package ru.university.procurement.service;

import ru.university.procurement.exception.ResourceNotFoundException;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import ru.university.procurement.repository.spec.SupplierSpecifications;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import ru.university.procurement.dto.SupplierRequest;
import ru.university.procurement.dto.SupplierResponse;
import ru.university.procurement.model.Supplier;
import ru.university.procurement.repository.SupplierRepository;

@Service
@RequiredArgsConstructor
public class SupplierService {

    private final SupplierRepository supplierRepository;

    @CacheEvict(cacheNames = "supplierCatalog", allEntries = true)
    @Transactional
    public SupplierResponse createSupplier(SupplierRequest request) {
        Supplier supplier = Supplier.builder()
                .name(request.name())
                .contactInfo(request.contactInfo())
                .build();
        return toResponse(supplierRepository.save(supplier));
    }

    @CacheEvict(cacheNames = "supplierCatalog", allEntries = true)
    @Transactional
    public SupplierResponse updateSupplier(Long id, SupplierRequest request) {

        Supplier existingSupplier = supplierRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Поставщик не найден"));

        existingSupplier.setName(request.name());
        existingSupplier.setContactInfo(request.contactInfo());

        return toResponse(supplierRepository.save(existingSupplier));
    }

    public List<SupplierResponse> getAllSuppliers() {
        return supplierRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Cacheable(cacheNames = "supplierCatalog")
    public List<SupplierResponse> getAllSuppliers(String sortBy) {
        if ("reliabilityScore".equals(sortBy)) {
            return getSuppliersSortedByRating();
        }

        return getAllSuppliers();
    }

    public Page<SupplierResponse> search(String name, Double minReliabilityScore, Pageable pageable) {
        return supplierRepository.findAll(
                SupplierSpecifications.nameContains(name)
                        .and(SupplierSpecifications.minReliabilityScore(minReliabilityScore)),
                pageable).map(this::toResponse);
    }

    public Optional<SupplierResponse> getSupplierById(Long id) {
        return supplierRepository.findById(id).map(this::toResponse);
    }

    public List<SupplierResponse> getSuppliersSortedByRating() {
        return supplierRepository.findAll().stream()
                .sorted(Comparator.comparing(
                        Supplier::getReliabilityScore,
                        Comparator.reverseOrder()))
                .map(this::toResponse)
                .toList();
    }

    @CacheEvict(cacheNames = "supplierCatalog", allEntries = true)
    @Transactional
    public void deleteSupplier(Long id) {

        Supplier existingSupplier = supplierRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Поставщик не найден"));

        supplierRepository.delete(existingSupplier);
    }

    private SupplierResponse toResponse(Supplier supplier) {
        return new SupplierResponse(supplier.getId(), supplier.getName(),
                supplier.getContactInfo(), supplier.getReliabilityScore());
    }
}
