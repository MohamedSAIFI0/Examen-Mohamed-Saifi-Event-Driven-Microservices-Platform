package saifi.net.orderflow.analytics.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import saifi.net.orderflow.analytics.dto.OrderAnalyticsDTO;
import saifi.net.orderflow.analytics.service.AnalyticsConsumerService;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Tag(name = "Analytics", description = "Real-Time Order Analytics via Kafka Streams")
public class AnalyticsController {

    private final AnalyticsConsumerService analyticsService;

    @GetMapping("/latest")
    @Operation(summary = "Get latest 5-second tumbling window analytics")
    public ResponseEntity<OrderAnalyticsDTO> getLatestAnalytics() {
        return ResponseEntity.ok(analyticsService.getLatest());
    }

    @GetMapping("/history")
    @Operation(summary = "Get recent window analytics history for charts and dashboards")
    public ResponseEntity<List<OrderAnalyticsDTO>> getAnalyticsHistory() {
        return ResponseEntity.ok(analyticsService.getHistory());
    }

    @GetMapping(value = "/live", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Subscribe to live real-time order analytics stream (SSE)")
    public SseEmitter streamLiveAnalytics() {
        return analyticsService.subscribeLive();
    }
}
