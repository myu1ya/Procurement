package ru.university.procurement.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import ru.university.procurement.dto.DeliveryRequest;
import ru.university.procurement.dto.ProcurementRequestInput;
import ru.university.procurement.dto.SupplierQuoteRequest;
import ru.university.procurement.dto.SupplierRequest;
import ru.university.procurement.model.ProcurementStatus;
import ru.university.procurement.model.PurchaseOrder;
import ru.university.procurement.model.PurchaseOrderStatus;
import ru.university.procurement.model.Supplier;
import ru.university.procurement.repository.ProcurementRequestRepository;
import ru.university.procurement.repository.PurchaseOrderRepository;
import ru.university.procurement.repository.SupplierRepository;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProcurementFullIntegrationTest {

    private static final String REQUESTS_URL = "/api/procurement-requests";
    private static final String ORDERS_URL = "/api/purchase-orders";
    private static final String SUPPLIERS_URL = "/api/suppliers";
    private static final String RATING_SORT = "reliabilityScore";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private SupplierRepository supplierRepository;
    @Autowired
    private ProcurementRequestRepository requestRepository;
    @Autowired
    private PurchaseOrderRepository orderRepository;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private CacheManager cacheManager;

    private Supplier supplier;

    @BeforeEach
    void setUp() {
        clearSupplierCache();
        supplier = supplierRepository.save(Supplier.builder()
                .name("Поставщик для проверки закупки")
                .contactInfo("Учебный контакт")
                .build());
    }

    @AfterEach
    void clearSupplierCache() {
        Objects.requireNonNull(cacheManager.getCache("supplierCatalog")).clear();
    }

    private RequestPostProcessor adminUser() {
        return user("admin").authorities(
                new SimpleGrantedAuthority("PROCUREMENT:READ"),
                new SimpleGrantedAuthority("PROCUREMENT:WRITE"),
                new SimpleGrantedAuthority("PROCUREMENT:APPROVE"),
                new SimpleGrantedAuthority("SUPPLIER:READ"),
                new SimpleGrantedAuthority("SUPPLIER:WRITE"));
    }

    @Test
    @DisplayName("Полный цикл закупки: заявка, предложение, заказ, приёмка и рейтинг")
    void fullProcurementFlow() throws Exception {
        ProcurementRequestInput request = new ProcurementRequestInput(
                "Бумага А4", 10, LocalDate.now().plusDays(10));

        String requestJson = mockMvc.perform(post(REQUESTS_URL)
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn().getResponse().getContentAsString();
        long requestId = objectMapper.readTree(requestJson).get("id").asLong();

        SupplierQuoteRequest quote = new SupplierQuoteRequest(
                supplier.getId(), BigDecimal.valueOf(100), 5);
        String quoteJson = mockMvc.perform(post(REQUESTS_URL + "/{id}/quotes", requestId)
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(quote)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.selected").value(false))
                .andReturn().getResponse().getContentAsString();
        long quoteId = objectMapper.readTree(quoteJson).get("id").asLong();

        String orderJson = mockMvc.perform(put(REQUESTS_URL + "/{id}/select-quote/{quoteId}", requestId, quoteId)
                        .with(adminUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.acceptedQuote.selected").value(true))
                .andReturn().getResponse().getContentAsString();
        long orderId = objectMapper.readTree(orderJson).get("id").asLong();
        LocalDate expectedDate = LocalDate.parse(objectMapper.readTree(orderJson)
                .get("expectedDeliveryDate").asText());

        DeliveryRequest delivery = new DeliveryRequest();
        delivery.setActualDeliveryDate(expectedDate);
        delivery.setActualTotalPrice(BigDecimal.valueOf(1000));
        delivery.setActualQuantity(10);

        mockMvc.perform(put(ORDERS_URL + "/{id}/receive", orderId)
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(delivery)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.actualQuantity").value(10));

        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get("/api/suppliers/{id}", supplier.getId()).with(adminUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reliabilityScore").value(5.0));

        PurchaseOrder savedOrder = orderRepository.findById(orderId).orElseThrow();
        assertThat(savedOrder.getStatus()).isEqualTo(PurchaseOrderStatus.DELIVERED);
        assertThat(savedOrder.getActualQuantity()).isEqualTo(10);
        assertThat(savedOrder.getAcceptedQuote().getId()).isEqualTo(quoteId);
        assertThat(requestRepository.findById(requestId).orElseThrow().getStatus())
                .isEqualTo(ProcurementStatus.ORDERED);
        assertThat(supplierRepository.findById(supplier.getId()).orElseThrow().getReliabilityScore())
                .isEqualTo(5.0);
    }

    @Test
    @DisplayName("Кэш поставщиков сбрасывается при создании поставщика")
    void caching_ShouldCacheSuppliersAndEvictOnCreate() throws Exception {
        mockMvc.perform(get(SUPPLIERS_URL).with(adminUser()).param("sortBy", RATING_SORT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %s)]", supplier.getId()).isNotEmpty());

        Cache cache = cacheManager.getCache("supplierCatalog");
        assertThat(cache).isNotNull();
        assertThat(cache.get(RATING_SORT)).isNotNull();

        SupplierRequest request = new SupplierRequest("Новый поставщик для теста кэша", "Учебный контакт");
        String responseJson = mockMvc.perform(post(SUPPLIERS_URL).with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long newSupplierId = objectMapper.readTree(responseJson).get("id").asLong();

        assertThat(cache.get(RATING_SORT)).isNull();

        mockMvc.perform(get(SUPPLIERS_URL).with(adminUser()).param("sortBy", RATING_SORT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %s)]", supplier.getId()).isNotEmpty())
                .andExpect(jsonPath("$[?(@.id == %s)]", newSupplierId).isNotEmpty());
        assertThat(cache.get(RATING_SORT)).isNotNull();
    }
}
