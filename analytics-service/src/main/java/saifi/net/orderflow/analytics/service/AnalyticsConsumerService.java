package saifi.net.orderflow.analytics.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import saifi.net.orderflow.analytics.dto.OrderAnalyticsDTO;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;

@Service
@Slf4j
public class AnalyticsConsumerService {

    private final AtomicReference<OrderAnalyticsDTO> latestAnalytics = new AtomicReference<>(
            OrderAnalyticsDTO.builder()
                    .windowStart(Instant.now())
                    .windowEnd(Instant.now())
                    .orderCount(0)
                    .totalAmount(0.0)
                    .averageAmount(0.0)
                    .build()
    );

    private final List<OrderAnalyticsDTO> history = Collections.synchronizedList(new ArrayList<>());
    private static final int MAX_HISTORY_SIZE = 50;

    private final CopyOnWriteArrayList<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    @KafkaListener(
            topics = "${orderflow.kafka.topic.order-analytics:order-analytics}",
            groupId = "analytics-consumer-group",
            properties = {
                    "spring.json.value.default.type=saifi.net.orderflow.analytics.dto.OrderAnalyticsDTO"
            }
    )
    public void onAnalyticsWindow(OrderAnalyticsDTO analytics) {
        log.info("Received Analytics Window: orders={}, total=${}, window=[{} - {}]",
                analytics.getOrderCount(), analytics.getTotalAmount(), analytics.getWindowStart(), analytics.getWindowEnd());

        latestAnalytics.set(analytics);

        history.add(analytics);
        while (history.size() > MAX_HISTORY_SIZE) {
            history.remove(0);
        }

        // Broadcast to SSE clients
        List<SseEmitter> deadEmitters = new ArrayList<>();
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name("analytics")
                        .data(analytics));
            } catch (IOException e) {
                deadEmitters.add(emitter);
            }
        }
        emitters.removeAll(deadEmitters);
    }

    public OrderAnalyticsDTO getLatest() {
        return latestAnalytics.get();
    }

    public List<OrderAnalyticsDTO> getHistory() {
        return new ArrayList<>(history);
    }

    public SseEmitter subscribeLive() {
        SseEmitter emitter = new SseEmitter(180_000L); // 3-minute timeout
        emitters.add(emitter);

        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));

        try {
            emitter.send(SseEmitter.event()
                    .name("init")
                    .data(latestAnalytics.get()));
        } catch (IOException e) {
            emitters.remove(emitter);
        }

        return emitter;
    }
}
