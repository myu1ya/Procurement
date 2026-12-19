package ru.university.procurement.integration;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.university.procurement.controller.SupplierQuoteController;
import ru.university.procurement.jwt.JwtAuthFilter;
import ru.university.procurement.service.SupplierQuoteService;

@WebMvcTest(controllers = SupplierQuoteController.class, excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthFilter.class))
@Import(UserControllerIntegrationTest.MethodSecurityConfiguration.class)
@WithMockUser(username = "buyer", authorities = {"PROCUREMENT:READ"})
class SupplierQuoteControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CacheManager cacheManager;

    @MockitoBean
    private SupplierQuoteService quotes;

    @Test
    void missingQuoteReturnsNotFound() throws Exception {
        when(quotes.getQuoteById(7L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/supplier-quotes/7")).andExpect(status().isNotFound());
    }
}
