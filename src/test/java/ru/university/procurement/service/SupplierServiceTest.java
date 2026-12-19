package ru.university.procurement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ru.university.procurement.dto.SupplierRequest;
import ru.university.procurement.dto.SupplierResponse;
import ru.university.procurement.model.Supplier;
import ru.university.procurement.repository.SupplierRepository;

@ExtendWith(MockitoExtension.class)
class SupplierServiceTest {

    @Mock
    private SupplierRepository repository;

    @InjectMocks
    private SupplierService service;

    private Supplier supplier;

    @BeforeEach
    void setUp() {
        supplier = Supplier.builder()
                .id(3L)
                .name("Поставщик бумаги")
                .contactInfo("Старый контакт")
                .reliabilityScore(4.5)
                .build();
    }

    @Test
    @DisplayName("updateSupplier обновляет имя и контакт, сохраняя рейтинг поставщика")
    void updateSupplier_WhenExists_ShouldKeepReliabilityScore() {
        SupplierRequest updateRequest = new SupplierRequest("Бумага и канцтовары", "Новый контакт");
        when(repository.findById(3L)).thenReturn(Optional.of(supplier));
        when(repository.save(any(Supplier.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SupplierResponse result = service.updateSupplier(3L, updateRequest);

        ArgumentCaptor<Supplier> savedSupplier = ArgumentCaptor.forClass(Supplier.class);
        verify(repository).save(savedSupplier.capture());
        assertEquals(4.5, savedSupplier.getValue().getReliabilityScore());
        assertEquals(3L, result.id());
        assertEquals("Бумага и канцтовары", result.name());
        assertEquals("Новый контакт", result.contactInfo());
        assertEquals(4.5, result.reliabilityScore());
    }
}
