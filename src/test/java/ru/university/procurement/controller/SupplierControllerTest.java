package ru.university.procurement.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import ru.university.procurement.dto.CsvImportResult;
import ru.university.procurement.dto.SupplierRequest;
import ru.university.procurement.exception.InvalidFileException;
import ru.university.procurement.exception.ResourceNotFoundException;
import ru.university.procurement.dto.SupplierResponse;
import ru.university.procurement.report.SupplierImportService;
import ru.university.procurement.service.SupplierService;

@ExtendWith(MockitoExtension.class)
class SupplierControllerTest {

    @Mock
    private SupplierService service;

    @Mock
    private SupplierImportService importService;

    @InjectMocks
    private SupplierController controller;

    private SupplierResponse sampleSupplier;
    private SupplierRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleRequest = new SupplierRequest("Поставщик бумаги", "Учебный контакт");
        sampleSupplier = new SupplierResponse(3L, sampleRequest.name(), sampleRequest.contactInfo(), 0.0);
    }

    @Test
    @DisplayName("getAllSuppliers передаёт сортировку и возвращает список из сервиса")
    void getAllSuppliers_ShouldReturnListFromService() {
        List<SupplierResponse> expected = List.of(sampleSupplier);
        when(service.getAllSuppliers("reliabilityScore")).thenReturn(expected);

        List<SupplierResponse> result = controller.getAllSuppliers("reliabilityScore");

        assertEquals(expected, result);
        verify(service).getAllSuppliers("reliabilityScore");
    }

    @Test
    @DisplayName("search передаёт фильтры и возвращает страницу из сервиса")
    void search_ShouldReturnPageFromService() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<SupplierResponse> expected = new PageImpl<>(List.of(sampleSupplier));
        when(service.search("бумага", 3.0, pageable)).thenReturn(expected);

        Page<SupplierResponse> result = controller.search("бумага", 3.0, pageable);

        assertEquals(expected, result);
        verify(service).search("бумага", 3.0, pageable);
    }

    @Test
    @DisplayName("getSupplierById возвращает найденного поставщика")
    void getSupplierById_WhenFound_ShouldReturnSupplier() {
        when(service.getSupplierById(3L)).thenReturn(Optional.of(sampleSupplier));

        SupplierResponse result = controller.getSupplierById(3L);

        assertEquals(sampleSupplier, result);
        verify(service).getSupplierById(3L);
    }

    @Test
    @DisplayName("getSupplierById выбрасывает исключение, если поставщика нет")
    void getSupplierById_WhenMissing_ShouldThrowException() {
        when(service.getSupplierById(3L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> controller.getSupplierById(3L));
    }

    @Test
    @DisplayName("createSupplier передаёт запрос сервису и возвращает созданного поставщика")
    void createSupplier_ShouldReturnCreatedSupplier() {
        when(service.createSupplier(sampleRequest)).thenReturn(sampleSupplier);

        SupplierResponse result = controller.createSupplier(sampleRequest);

        assertEquals(sampleSupplier, result);
        verify(service).createSupplier(sampleRequest);
    }

    @Test
    @DisplayName("updateSupplier передаёт ID и запрос и возвращает обновлённого поставщика")
    void updateSupplier_ShouldReturnUpdatedSupplier() {
        when(service.updateSupplier(3L, sampleRequest)).thenReturn(sampleSupplier);

        SupplierResponse result = controller.updateSupplier(3L, sampleRequest);

        assertEquals(sampleSupplier, result);
        verify(service).updateSupplier(3L, sampleRequest);
    }

    @Test
    @DisplayName("deleteSupplier передаёт ID поставщика в сервис удаления")
    void deleteSupplier_ShouldCallService() {
        controller.deleteSupplier(3L);

        verify(service).deleteSupplier(3L);
    }

    @Test
    @DisplayName("importCsv передаёт поток чтения и возвращает результат импорта")
    void importCsv_WhenValidFile_ShouldReturnImportResult() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        InputStream input = new ByteArrayInputStream("name,contactInfo\nPaper,Contact".getBytes(StandardCharsets.UTF_8));
        CsvImportResult expected = new CsvImportResult(1, 1, 0, List.of());
        when(file.getInputStream()).thenReturn(input);
        when(importService.importCsv(input)).thenReturn(expected);

        CsvImportResult result = controller.importCsv(file);

        assertEquals(expected, result);
        verify(importService).importCsv(input);
    }

    @Test
    @DisplayName("importCsv выбрасывает InvalidFileException при ошибке чтения")
    void importCsv_WhenReadFails_ShouldThrowInvalidFileException() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getInputStream()).thenThrow(new IOException("Ошибка чтения файла"));

        assertThrows(InvalidFileException.class, () -> controller.importCsv(file));
        verifyNoInteractions(importService);
    }
}
