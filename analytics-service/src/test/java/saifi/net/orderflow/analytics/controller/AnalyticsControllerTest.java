package saifi.net.orderflow.analytics.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import saifi.net.orderflow.analytics.dto.OrderAnalyticsDTO;
import saifi.net.orderflow.analytics.service.AnalyticsConsumerService;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AnalyticsControllerTest {

    private MockMvc mockMvc;

    @Mock
    private AnalyticsConsumerService analyticsService;

    @InjectMocks
    private AnalyticsController analyticsController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(analyticsController).build();
    }

    @Test
    @DisplayName("GET /api/analytics/latest should return latest tumbling window data")
    void shouldReturnLatestAnalytics() throws Exception {
        OrderAnalyticsDTO mockDto = OrderAnalyticsDTO.builder()
                .windowStart(Instant.parse("2026-11-30T10:00:00Z"))
                .windowEnd(Instant.parse("2026-11-30T10:00:05Z"))
                .orderCount(5)
                .totalAmount(1250.50)
                .averageAmount(250.10)
                .build();

        when(analyticsService.getLatest()).thenReturn(mockDto);

        mockMvc.perform(get("/api/analytics/latest")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderCount").value(5))
                .andExpect(jsonPath("$.totalAmount").value(1250.50))
                .andExpect(jsonPath("$.averageAmount").value(250.10));
    }

    @Test
    @DisplayName("GET /api/analytics/history should return historical windows")
    void shouldReturnHistory() throws Exception {
        OrderAnalyticsDTO mockDto = OrderAnalyticsDTO.builder()
                .windowStart(Instant.parse("2026-11-30T10:00:00Z"))
                .windowEnd(Instant.parse("2026-11-30T10:00:05Z"))
                .orderCount(3)
                .totalAmount(750.0)
                .averageAmount(250.0)
                .build();

        when(analyticsService.getHistory()).thenReturn(List.of(mockDto));

        mockMvc.perform(get("/api/analytics/history")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderCount").value(3))
                .andExpect(jsonPath("$[0].totalAmount").value(750.0));
    }

    @Test
    @DisplayName("GET /api/analytics/live should establish SSE connection")
    void shouldEstablishSseStream() throws Exception {
        when(analyticsService.subscribeLive()).thenReturn(new SseEmitter());

        mockMvc.perform(get("/api/analytics/live")
                        .accept(MediaType.TEXT_EVENT_STREAM_VALUE))
                .andExpect(status().isOk());
    }
}
