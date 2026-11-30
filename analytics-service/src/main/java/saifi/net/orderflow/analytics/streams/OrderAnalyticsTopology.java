package saifi.net.orderflow.analytics.streams;

import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.utils.Bytes;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.Grouped;
import org.apache.kafka.streams.kstream.KStream;
import org.apache.kafka.streams.kstream.Materialized;
import org.apache.kafka.streams.kstream.Produced;
import org.apache.kafka.streams.kstream.TimeWindows;
import org.apache.kafka.streams.state.WindowStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import saifi.net.orderflow.analytics.dto.OrderAnalyticsDTO;
import saifi.net.orderflow.analytics.serde.CustomJsonSerde;
import saifi.net.orderflow.common.dto.OrderEventDTO;
import saifi.net.orderflow.common.enums.OrderStatus;

import java.time.Duration;

@Configuration
@EnableKafkaStreams
public class OrderAnalyticsTopology {

    public static final String STORE_NAME = "order-analytics-store";
    public static final String GLOBAL_KEY = "GLOBAL_ORDERS";

    @Value("${orderflow.kafka.topic.order-events:order-events}")
    private String inputTopic;

    @Value("${orderflow.kafka.topic.order-analytics:order-analytics}")
    private String outputTopic;

    @Value("${orderflow.analytics.window-duration-seconds:5}")
    private int windowDurationSeconds;

    @Bean
    public KStream<String, OrderAnalyticsDTO> orderAnalyticsStream(StreamsBuilder streamsBuilder) {
        CustomJsonSerde<OrderEventDTO> orderEventSerde = new CustomJsonSerde<>(OrderEventDTO.class);
        CustomJsonSerde<OrderAnalyticsDTO> analyticsSerde = new CustomJsonSerde<>(OrderAnalyticsDTO.class);

        KStream<String, OrderEventDTO> stream = streamsBuilder.stream(
                inputTopic,
                Consumed.with(Serdes.String(), orderEventSerde)
        );

        KStream<String, OrderAnalyticsDTO> aggregatedStream = stream
                .filter((key, event) -> event != null && OrderStatus.ACTIVATED.equals(event.getStatus()))
                .selectKey((key, event) -> GLOBAL_KEY)
                .groupByKey(Grouped.with(Serdes.String(), orderEventSerde))
                .windowedBy(TimeWindows.ofSizeWithNoGrace(Duration.ofSeconds(windowDurationSeconds)))
                .aggregate(
                        OrderAnalyticsDTO::new,
                        (key, event, aggregate) -> aggregate.aggregate(event),
                        Materialized.<String, OrderAnalyticsDTO, WindowStore<Bytes, byte[]>>as(STORE_NAME)
                                .withKeySerde(Serdes.String())
                                .withValueSerde(analyticsSerde)
                )
                .toStream()
                .map((windowedKey, aggregate) -> {
                    OrderAnalyticsDTO enriched = aggregate.toBuilder()
                            .windowStart(windowedKey.window().startTime())
                            .windowEnd(windowedKey.window().endTime())
                            .build();
                    return KeyValue.pair(windowedKey.key(), enriched);
                });

        aggregatedStream.to(outputTopic, Produced.with(Serdes.String(), analyticsSerde));

        return aggregatedStream;
    }
}
