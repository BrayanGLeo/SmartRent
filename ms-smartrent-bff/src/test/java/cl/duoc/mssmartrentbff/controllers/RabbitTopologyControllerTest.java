package cl.duoc.mssmartrentbff.controllers;

import cl.duoc.mssmartrentbff.dto.RabbitBindingRequestDto;
import cl.duoc.mssmartrentbff.dto.RabbitExchangeRequestDto;
import cl.duoc.mssmartrentbff.dto.RabbitQueueRequestDto;
import cl.duoc.mssmartrentbff.services.RabbitAdminService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RabbitTopologyControllerTest {

    @Mock
    private RabbitAdminService rabbitAdminService;

    @InjectMocks
    private RabbitTopologyController controller;

    @Test
    void queuesCrud_ShouldDelegateToRabbitAdminService() {
        List<Map<String, Object>> queues = List.of(Map.of("name", "q.cmd.email", "durable", true));
        when(rabbitAdminService.listQueues()).thenReturn(queues);

        ResponseEntity<Object> listResp = controller.getQueues();
        assertEquals(HttpStatus.OK, listResp.getStatusCode());
        assertEquals(queues, listResp.getBody());

        RabbitQueueRequestDto req = new RabbitQueueRequestDto("q.cmd.test", true, false, "q.cmd.test.dlq");
        Map<String, Object> createdMap = req.toMap();
        when(rabbitAdminService.createQueue(any())).thenReturn(createdMap);

        ResponseEntity<Object> createResp = controller.createQueue(req);
        assertEquals(HttpStatus.CREATED, createResp.getStatusCode());
        assertEquals(createdMap, createResp.getBody());

        ResponseEntity<Object> deleteResp = controller.deleteQueue("q.cmd.test");
        assertEquals(HttpStatus.NO_CONTENT, deleteResp.getStatusCode());
        verify(rabbitAdminService).deleteQueue("q.cmd.test");
    }

    @Test
    void exchangesAndBindingsCrud_ShouldDelegateToRabbitAdminService() {
        when(rabbitAdminService.listExchanges(false)).thenReturn(List.of(Map.of("name", "cmd.direct")));
        assertEquals(HttpStatus.OK, controller.getExchanges(false).getStatusCode());

        RabbitExchangeRequestDto exReq = new RabbitExchangeRequestDto("cmd.custom", "topic", true, false);
        when(rabbitAdminService.createExchange(any())).thenReturn(exReq.toMap());
        assertEquals(HttpStatus.CREATED, controller.createExchange(exReq).getStatusCode());

        assertEquals(HttpStatus.NO_CONTENT, controller.deleteExchange("cmd.custom").getStatusCode());
        verify(rabbitAdminService).deleteExchange("cmd.custom");

        when(rabbitAdminService.listBindings()).thenReturn(List.of(Map.of("source", "cmd.direct")));
        assertEquals(HttpStatus.OK, controller.getBindings().getStatusCode());

        RabbitBindingRequestDto bindReq = new RabbitBindingRequestDto("cmd.direct", "q.cmd.email", "email.send");
        when(rabbitAdminService.createBinding(any())).thenReturn(bindReq.toMap());
        assertEquals(HttpStatus.CREATED, controller.createBinding(bindReq).getStatusCode());

        assertEquals(HttpStatus.NO_CONTENT, controller.deleteBinding(bindReq).getStatusCode());
        verify(rabbitAdminService).deleteBinding(any());
    }

    @Test
    void errorHandling_ShouldMapValidation400NotFound404AndBrokerDown503() {
        when(rabbitAdminService.createQueue(any())).thenThrow(new IllegalArgumentException("Nombre inválido"));
        assertEquals(HttpStatus.BAD_REQUEST, controller.createQueue(new RabbitQueueRequestDto()).getStatusCode());

        doThrow(HttpClientErrorException.NotFound.create(
                HttpStatus.NOT_FOUND, "Not Found", null, null, null))
                .when(rabbitAdminService).deleteQueue("q.missing");
        assertEquals(HttpStatus.NOT_FOUND, controller.deleteQueue("q.missing").getStatusCode());

        when(rabbitAdminService.listQueues()).thenThrow(new ResourceAccessException("Connection refused"));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, controller.getQueues().getStatusCode());
    }
}
