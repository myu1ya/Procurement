package ru.university.procurement.integration;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.university.procurement.controller.SupplierController;
import ru.university.procurement.jwt.JwtAuthFilter;
import ru.university.procurement.dto.SupplierResponse;
import ru.university.procurement.report.SupplierImportService;
import ru.university.procurement.service.SupplierService;

@WebMvcTest(controllers = SupplierController.class, excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthFilter.class))
@Import(UserControllerIntegrationTest.MethodSecurityConfiguration.class)
@WithMockUser(username = "buyer", authorities = {"SUPPLIER:READ", "SUPPLIER:WRITE"})
class SupplierControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CacheManager cacheManager;

    @MockitoBean
    private SupplierService suppliers;
    @MockitoBean
    private SupplierImportService importer;

    @Test
    void getSupplierReturnsJson() throws Exception {
        when(suppliers.getSupplierById(3L))
                .thenReturn(Optional.of(new SupplierResponse(3L, "Test supplier", "Test contact", 4.5)));

        mockMvc.perform(get("/api/suppliers/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.name").value("Test supplier"))
                .andExpect(jsonPath("$.contactInfo").value("Test contact"))
                .andExpect(jsonPath("$.reliabilityScore").value(4.5));
    }

    @Test
    @DisplayName("POST /api/suppliers возвращает 400 при пустом имени")
    void createSupplierWithBlankNameReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/suppliers").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","contactInfo":"Тестовый контакт"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("name: Укажите имя поставщика"));
        verifyNoInteractions(suppliers);
    }

    @Test
    @DisplayName("PUT /api/suppliers/{id} возвращает 400 при пустом имени")
    void updateSupplierWithBlankNameReturnsBadRequest() throws Exception {
        mockMvc.perform(put("/api/suppliers/3").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","contactInfo":"Тестовый контакт"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("name: Укажите имя поставщика"));
        verifyNoInteractions(suppliers);
    }

    @Test
    void emptyCsvReturnsBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "suppliers.csv", "text/csv", new byte[0]);

        mockMvc.perform(multipart("/api/suppliers/import").file(file).with(csrf()))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(importer);
    }
}
