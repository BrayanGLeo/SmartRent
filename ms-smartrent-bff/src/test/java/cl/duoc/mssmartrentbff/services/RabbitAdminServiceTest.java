package cl.duoc.mssmartrentbff.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("unchecked")
class RabbitAdminServiceTest {

    @Mock
    private RestTemplate restTemplate;

    private RabbitAdminService service;

    @BeforeEach
    void setUp() {
        service = new RabbitAdminService(restTemplate, "http://172.31.29.239:15672/", "guest", "guest", "/");
    }

    @Test
    void listQueues_encodesDefaultVhostAndMapsFields() {
        List<Map<String, Object>> rawQueues = List.of(
                Map.of(
                        "name", "q.cmd.email",
                        "durable", true,
                        "auto_delete", false,
                        "messages", 3,
                        "consumers", 1,
                        "state", "running",
                        "arguments", Map.of("x-dead-letter-routing-key", "q.cmd.email.dlq")
                ),
                Map.of(
                        "name", "q.cmd.email.dlq",
                        "durable", true,
                        "auto_delete", false,
                        "messages", 0,
                        "consumers", 0
                )
        );
        when(restTemplate.exchange(
                eq(URI.create("http://172.31.29.239:15672/api/queues/%2F")),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                any(ParameterizedTypeReference.class)
        )).thenReturn(ResponseEntity.ok(rawQueues));

        List<Map<String, Object>> result = service.listQueues();

        assertEquals(2, result.size());
        assertEquals("standard", result.get(0).get("type"));
        assertEquals("q.cmd.email.dlq", result.get(0).get("dlqAssociated"));
        assertEquals(3L, result.get(0).get("messages"));
        assertEquals(true, result.get(0).get("isOfficial"));
        assertEquals("dlq", result.get(1).get("type"));
    }

    @Test
    void createAndDeleteQueue_callsManagementApiAndValidatesName() {
        when(restTemplate.exchange(
                eq(URI.create("http://172.31.29.239:15672/api/queues/%2F/q.custom.orders")),
                eq(HttpMethod.PUT),
                any(HttpEntity.class),
                eq(Void.class)
        )).thenReturn(ResponseEntity.noContent().build());

        Map<String, Object> created = service.createQueue(Map.of(
                "name", "q.custom.orders",
                "durable", true,
                "dlqAssociated", "q.custom.orders.dlq"
        ));

        assertEquals("q.custom.orders", created.get("name"));
        assertEquals("q.custom.orders.dlq", created.get("dlqAssociated"));

        service.deleteQueue("q.custom.orders");
        verify(restTemplate).exchange(
                eq(URI.create("http://172.31.29.239:15672/api/queues/%2F/q.custom.orders")),
                eq(HttpMethod.DELETE),
                any(HttpEntity.class),
                eq(Void.class)
        );

        assertThrows(IllegalArgumentException.class, () -> service.createQueue(Map.of("name", "bad name!")));
        assertThrows(IllegalArgumentException.class, () -> service.createQueue(null));
    }

    @Test
    void listExchangesAndBindings_filtersInternalAndDefaultEntries() {
        when(restTemplate.exchange(
                eq(URI.create("http://172.31.29.239:15672/api/exchanges/%2F")),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                any(ParameterizedTypeReference.class)
        )).thenReturn(ResponseEntity.ok(List.of(
                Map.of("name", "", "type", "direct"),
                Map.of("name", "amq.direct", "type", "direct"),
                Map.of("name", "cmd.direct", "type", "direct", "durable", true)
        )));

        List<Map<String, Object>> visible = service.listExchanges(false);
        assertEquals(1, visible.size());
        assertEquals("cmd.direct", visible.get(0).get("name"));
        assertEquals(true, visible.get(0).get("isOfficial"));

        when(restTemplate.exchange(
                eq(URI.create("http://172.31.29.239:15672/api/bindings/%2F")),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                any(ParameterizedTypeReference.class)
        )).thenReturn(ResponseEntity.ok(List.of(
                Map.of("source", "", "destination", "q.cmd.email", "routing_key", "q.cmd.email", "properties_key", "q.cmd.email"),
                Map.of("source", "cmd.direct", "destination", "q.cmd.email", "routing_key", "email.send", "properties_key", "email.send")
        )));

        List<Map<String, Object>> bindings = service.listBindings();
        assertEquals(1, bindings.size());
        assertEquals("email.send", bindings.get(0).get("routingKey"));
    }

    @Test
    void createExchangeAndBindings_validatesAndCallsApi() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createExchange(Map.of("name", "x.bad", "type", "invalid")));

        service.createExchange(Map.of("name", "x.custom", "type", "topic", "durable", true));
        verify(restTemplate).exchange(
                eq(URI.create("http://172.31.29.239:15672/api/exchanges/%2F/x.custom")),
                eq(HttpMethod.PUT),
                any(HttpEntity.class),
                eq(Void.class)
        );

        service.createBinding(Map.of("source", "x.custom", "destination", "q.cmd.email", "routingKey", "email.test"));
        ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
        verify(restTemplate).exchange(uriCaptor.capture(), eq(HttpMethod.POST), any(HttpEntity.class), eq(Void.class));
        assertEquals("http://172.31.29.239:15672/api/bindings/%2F/e/x.custom/q/q.cmd.email", uriCaptor.getValue().toString());

        service.deleteBinding(Map.of("source", "x.custom", "destination", "q.cmd.email", "propertiesKey", "email.test"));
        verify(restTemplate).exchange(
                eq(URI.create("http://172.31.29.239:15672/api/bindings/%2F/e/x.custom/q/q.cmd.email/email.test")),
                eq(HttpMethod.DELETE),
                any(HttpEntity.class),
                eq(Void.class)
        );
    }
}
