package saifi.net.orderflow.analytics.streams;

import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TestInputTopic;
import org.apache.kafka.streams.TestOutputTopic;
import org.apache.kafka.streams.Topology;
import org.apache.kafka.streams.TopologyTestDriver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import saifi.net.orderflow.analytics.dto.OrderAnalyticsDTO;
import saifi.net.orderflow.analytics.serde.CustomJsonSerde;
import saifi.net.orderflow.common.dto.OrderEventDTO;
import saifi.net.orderflow.common.enums.OrderStatus;

import java.time.Instant;
import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

class OrderAnalyticsTopologyTest {

    private TopologyTestDriver testDriver;
    private TestInputTopic<String, OrderEventDTO> inputTopic;
    private TestOutputTopic<String, OrderAnalyticsDTO> outputTopic;

    private static final String INPUT_TOPIC = "order-events";
    private static final String OUTPUT_TOPIC = "order-analytics";

    @BeforeEach
    void setUp() {
        OrderAnalyticsTopology topologyConfig = new OrderAnalyticsTopology();
        ReflectionTestUtils.setField(topologyConfig, "inputTopic", INPUT_TOPIC);
        ReflectionTestUtils.setField(topologyConfig, "outputTopic", OUTPUT_TOPIC);
        ReflectionTestUtils.setField(topologyConfig, "windowDurationSeconds", 5);

        StreamsBuilder streamsBuilder = new StreamsBuilder();
        topologyConfig.orderAnalyticsStream(streamsBuilder);
        Topology topology = streamsBuilder.build();

        Properties props = new Properties();
        props.put(StreamsConfig.APPLICATION_ID_CONFIG, "test-analytics-app");
        props.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "dummy:1234");
        props.put(StreamsConfig.DEFAULT_KEY_SERDE_CLASS_CONFIG, Serdes.String().getClass().getName());
        props.put(StreamsConfig.DEFAULT_VALUE_SERDE_CLASS_CONFIG, Serdes.String().getClass().getName());

        testDriver = new TopologyTestDriver(topology, props);

        CustomJsonSerde<OrderEventDTO> inputSerde = new CustomJsonSerde<>(OrderEventDTO.class);
        CustomJsonSerde<OrderAnalyticsDTO> outputSerde = new CustomJsonSerde<>(OrderAnalyticsDTO.class);

        inputTopic = testDriver.createInputTopic(
                INPUT_TOPIC,
                new StringSerializer(),
                inputSerde.serializer()
        );

        outputTopic = testDriver.createOutputTopic(
                OUTPUT_TOPIC,
                new StringDeserializer(),
                outputSerde.deserializer()
        );
    }

    @AfterEach
    void tearDown() {
        if (testDriver != null) {
            testDriver.close();
        }
    }

    @Test
    @DisplayName("Should aggregate activated orders within a 5-second tumbling window")
    void shouldAggregateOrdersWithin5SecondWindow() {
        Instant t0 = Instant.parse("2026-11-30T10:00:00Z");

        OrderEventDTO order1 = OrderEventDTO.builder()
                .orderId("ord-1")
                .customerId("cust-1")
                .status(OrderStatus.ACTIVATED)
                .totalAmount(150.0)
                .itemCount(2)
                .timestamp(t0)
                .build();

        OrderEventDTO order2 = OrderEventDTO.builder()
                .orderId("ord-2")
                .customerId("cust-2")
                .status(OrderStatus.ACTIVATED)
                .totalAmount(250.0)
                .itemCount(3)
                .timestamp(t0.plusSeconds(2))
                .build();

        inputTopic.pipeInput("ord-1", order1, t0);
        inputTopic.pipeInput("ord-2", order2, t0.plusSeconds(2));

        List<OrderAnalyticsDTO> outputs = outputTopic.readValuesToList();
        assertThat(outputs).isNotEmpty();

        // The last output for this window reflects the cumulative aggregation of both orders
        OrderAnalyticsDTO finalAggregate = outputs.get(outputs.size() - 1);
        assertThat(finalAggregate.getOrderCount()).isEqualTo(2);
        assertThat(finalAggregate.getTotalAmount()).isEqualTo(400.0);
        assertThat(finalAggregate.getAverageAmount()).isEqualTo(200.0);
    }

    @Test
    @DisplayName("Should filter out non-ACTIVATED orders from analytics")
    void shouldFilterNonActivatedOrders() {
        Instant t0 = Instant.parse("2026-11-30T10:00:00Z");

        OrderEventDTO createdOrder = OrderEventDTO.builder()
                .orderId("ord-1")
                .customerId("cust-1")
                .status(OrderStatus.CREATED)
                .totalAmount(500.0)
                .itemCount(1)
                .timestamp(t0)
                .build();

        OrderEventDTO cancelledOrder = OrderEventDTO.builder()
                .orderId("ord-2")
                .customerId("cust-2")
                .status(OrderStatus.CANCELLED)
                .totalAmount(300.0)
                .itemCount(1)
                .timestamp(t0.plusSeconds(1))
                .build();

        inputTopic.pipeInput("ord-1", createdOrder, t0);
        inputTopic.pipeInput("ord-2", cancelledOrder, t0.plusSeconds(1));

        List<OrderAnalyticsDTO> outputs = outputTopic.readValuesToList();
        assertThat(outputs).isEmpty();
    }

    @Test
    @DisplayName("Should start new tumbling window when time advances beyond 5 seconds")
    void shouldStartNewWindowAfter5Seconds() {
        Instant t0 = Instant.parse("2026-11-30T10:00:00Z");

        // Window 1: [10:00:00 - 10:00:05)
        OrderEventDTO order1 = OrderEventDTO.builder()
                .orderId("ord-1")
                .customerId("cust-1")
                .status(OrderStatus.ACTIVATED)
                .totalAmount(100.0)
                .itemCount(1)
                .timestamp(t0)
                .build();

        // Window 2: [10:00:06 - 10:00:11)
        Instant t1 = t0.plusSeconds(6);
        OrderEventDTO order2 = OrderEventDTO.builder()
                .orderId("ord-2")
                .customerId("cust-2")
                .status(OrderStatus.ACTIVATED)
                .totalAmount(300.0)
                .itemCount(2)
                .timestamp(t1)
                .build();

        inputTopic.pipeInput("ord-1", order1, t0);
        inputTopic.pipeInput("ord-2", order2, t1);

        List<OrderAnalyticsDTO> outputs = outputTopic.readValuesToList();
        assertThat(outputs).hasSize(2);

        OrderAnalyticsDTO window1 = outputs.get(0);
        assertThat(window1.getOrderCount()).isEqualTo(1);
        assertThat(window1.getTotalAmount()).isEqualTo(100.0);

        OrderAnalyticsDTO window2 = outputs.get(1);
        assertThat(window2.getOrderCount()).isEqualTo(1);
        assertThat(window2.getTotalAmount()).isEqualTo(300.0);
    }
}
