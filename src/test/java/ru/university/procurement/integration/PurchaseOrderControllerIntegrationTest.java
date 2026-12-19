package ru.university.procurement.integration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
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
import ru.university.procurement.controller.PurchaseOrderController;
import ru.university.procurement.dto.DeliveryRequest;
import ru.university.procurement.jwt.JwtAuthFilter;
import ru.university.procurement.model.PurchaseOrder;
import ru.university.procurement.model.PurchaseOrderStatus;
import ru.university.procurement.service.PurchaseOrderService;

@WebMvcTest(controllers = PurchaseOrderController.class, excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthFilter.class))
@Import(UserControllerIntegrationTest.MethodSecurityConfiguration.class)
@WithMockUser(username = "buyer", authorities = {"PROCUREMENT:READ", "PROCUREMENT:APPROVE"})
class PurchaseOrderControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CacheManager cacheManager;

    @MockitoBean
    private PurchaseOrderService orders;

    @Test
    void receiveOrderBindsDeliveryDetails() throws Exception {
        when(orders.receiveOrder(eq(8L), any(DeliveryRequest.class)))
                .thenReturn(PurchaseOrder.builder().id(8L).status(PurchaseOrderStatus.DELIVERED)
                        .actualQuantity(10).build());

        mockMvc.perform(put("/api/purchase-orders/8/receive").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"actualDeliveryDate":"2026-12-05","actualTotalPrice":500,"actualQuantity":10}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.actualQuantity").value(10));
        verify(orders).receiveOrder(eq(8L), argThat(delivery ->
                LocalDate.of(2026, 12, 5).equals(delivery.getActualDeliveryDate())
                        && delivery.getActualTotalPrice().intValueExact() == 500
                        && delivery.getActualQuantity() == 10));
    }

    @Test
    void missingOrderReturnsNotFound() throws Exception {
        when(orders.getOrderById(8L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/purchase-orders/8")).andExpect(status().isNotFound());
    }
}
