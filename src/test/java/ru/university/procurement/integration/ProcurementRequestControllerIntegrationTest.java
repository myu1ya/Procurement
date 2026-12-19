package ru.university.procurement.integration;

import java.math.BigDecimal;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.university.procurement.controller.ProcurementRequestController;
import ru.university.procurement.dto.SupplierQuoteRequest;
import ru.university.procurement.jwt.JwtAuthFilter;
import ru.university.procurement.model.ProcurementRequest;
import ru.university.procurement.model.ProcurementStatus;
import ru.university.procurement.model.SupplierQuote;
import ru.university.procurement.model.PurchaseOrder;
import ru.university.procurement.model.PurchaseOrderStatus;
import ru.university.procurement.service.ProcurementRequestService;
import ru.university.procurement.service.PurchaseOrderService;
import ru.university.procurement.service.SupplierQuoteService;

@WebMvcTest(controllers = ProcurementRequestController.class, excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthFilter.class))
@Import(UserControllerIntegrationTest.MethodSecurityConfiguration.class)
@WithMockUser(username = "manager", authorities = {"PROCUREMENT:APPROVE"})
class ProcurementRequestControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CacheManager cacheManager;

    @MockitoBean
    private ProcurementRequestService requests;
    @MockitoBean
    private SupplierQuoteService quotes;
    @MockitoBean
    private PurchaseOrderService orders;

    @Test
    @DisplayName("POST /api/procurement-requests возвращает 400 при количестве 0")
    @WithMockUser(username = "buyer", authorities = "PROCUREMENT:WRITE")
    void createRequestWithZeroQuantityReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/procurement-requests").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"itemDescription":"Бумага А4","quantity":0,"neededBy":"2026-12-20"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("quantity: Количество должно быть больше нуля"));
        verifyNoInteractions(requests);
    }

    @Test
    void updateStatusBindsPathAndQueryParameters() throws Exception {
        when(requests.updateRequestStatus(4L, ProcurementStatus.QUOTES_COLLECTED))
                .thenReturn(ProcurementRequest.builder().id(4L).status(ProcurementStatus.QUOTES_COLLECTED).build());

        mockMvc.perform(put("/api/procurement-requests/4/status").with(csrf()).param("status", "QUOTES_COLLECTED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("QUOTES_COLLECTED"));
        verify(requests).updateRequestStatus(4L, ProcurementStatus.QUOTES_COLLECTED);
    }

    @Test
    @WithMockUser(username = "buyer", authorities = "PROCUREMENT:WRITE")
    void addQuoteThroughRequest() throws Exception {
        SupplierQuoteRequest input = new SupplierQuoteRequest(3L, new BigDecimal("100"), 5);
        when(quotes.createQuote(4L, input)).thenReturn(SupplierQuote.builder().id(7L).build());

        mockMvc.perform(post("/api/procurement-requests/4/quotes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"supplierId":3,"pricePerUnit":100,"leadTimeDays":5}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));
        verify(quotes).createQuote(4L, input);
    }

    @Test
    @WithMockUser(username = "buyer", authorities = "PROCUREMENT:WRITE")
    void addQuoteWithInvalidFieldsReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/procurement-requests/4/quotes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"supplierId":0,"pricePerUnit":0,"leadTimeDays":-1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(quotes);
    }

    @Test
    void selectQuoteReturnsCreatedOrder() throws Exception {
        when(orders.createOrderFromQuote(4L, 7L))
                .thenReturn(PurchaseOrder.builder().id(8L).status(PurchaseOrderStatus.PENDING).build());

        mockMvc.perform(put("/api/procurement-requests/4/select-quote/7").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(8))
                .andExpect(jsonPath("$.status").value("PENDING"));
        verify(orders).createOrderFromQuote(4L, 7L);
    }

    @Test
    @WithMockUser(username = "buyer", authorities = "PROCUREMENT:WRITE")
    void buyerCannotSelectQuoteAndCreateOrder() throws Exception {
        mockMvc.perform(put("/api/procurement-requests/4/select-quote/7").with(csrf()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(orders);
    }
}
