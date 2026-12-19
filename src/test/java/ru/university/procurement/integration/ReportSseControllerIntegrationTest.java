package ru.university.procurement.integration;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import ru.university.procurement.controller.ReportSseController;
import ru.university.procurement.dto.ReportComplitedEvent;
import ru.university.procurement.jwt.JwtAuthFilter;

@WebMvcTest(controllers = ReportSseController.class, excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthFilter.class))
@WithMockUser(username = "buyer", roles = "USER")
class ReportSseControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CacheManager cacheManager;

    @Autowired
    private ReportSseController controller;

    @Test
    void streamSendsReportReadyEvent() throws Exception {
        MvcResult stream = mockMvc.perform(get("/api/reports/stream").accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM))
                .andReturn();

        controller.onReportCompleted(new ReportComplitedEvent("report-42", "READY"));

        String body = stream.getResponse().getContentAsString();
        assertTrue(body.contains("id:report-42"));
        assertTrue(body.contains("event:report-ready"));
    }
}
