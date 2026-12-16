package cl.duoc.mssmartrentrentals.events;

import cl.duoc.mssmartrentrentals.entities.Rental;
import cl.duoc.mssmartrentrentals.services.RentalService;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderCreatedListenerTest {

    @Mock
    private RentalService rentalService;

    @InjectMocks
    private OrderCreatedListener listener;

    @Test
    void onOrderCreated_ShouldCreateRentalForEachItemAndSendManualAck() throws Exception {
        Channel channel = mock(Channel.class);
        Map<String, Object> event = Map.of(
                "orderId", 100L,
                "userId", "cliente@smartrent.cl",
                "items", List.of(
                        Map.of("machineId", 2L, "machineName", "Retroexcavadora", "dailyPrice", 120000.0),
                        Map.of("machineId", 7L, "machineName", "Plataforma JLG", "dailyPrice", 95000.0)
                )
        );

        listener.onOrderCreated(event, channel, 1L);

        ArgumentCaptor<Rental> captor = ArgumentCaptor.forClass(Rental.class);
        verify(rentalService, times(2)).createRental(captor.capture());
        verify(channel).basicAck(1L, false);

        List<Rental> created = captor.getAllValues();
        assertEquals(2L, created.get(0).getMachineId());
        assertEquals("cliente@smartrent.cl", created.get(0).getUserId());
        assertEquals(7L, created.get(1).getMachineId());
    }

    @Test
    void onOrderCreated_HandlesNullSimulatedErrorAndDbFailureWithManualNackToDlq() throws Exception {
        Channel channel = mock(Channel.class);

        listener.onOrderCreated(null, channel, 2L);
        verify(rentalService, never()).createRental(any());
        verify(channel).basicNack(2L, false, false);

        listener.onOrderCreated(Map.of("simulateError", true), channel, 3L);
        verify(channel).basicNack(3L, false, false);

        listener.onOrderCreated(Map.of("userId", "u1"), channel, 4L);
        verify(channel).basicAck(4L, false);

        listener.onOrderCreated(Map.of("items", List.of(
                Map.of("machineId", "5"),
                Map.of("machineId", "invalid"),
                "not-a-map"
        )), channel, 5L);
        verify(channel).basicAck(5L, false);

        when(rentalService.createRental(any())).thenThrow(new RuntimeException("DB fail"));
        listener.onOrderCreated(Map.of("userId", "u2"), channel, 6L);
        verify(channel).basicNack(6L, false, false);

        ArgumentCaptor<Rental> captor = ArgumentCaptor.forClass(Rental.class);
        verify(rentalService, times(5)).createRental(captor.capture());
        assertEquals(1L, captor.getAllValues().get(0).getMachineId());
        assertEquals(5L, captor.getAllValues().get(1).getMachineId());
        assertEquals(1L, captor.getAllValues().get(2).getMachineId());
        assertEquals(1L, captor.getAllValues().get(3).getMachineId());
    }

    @Test
    void onOrderCreated_WhenExpressOrder_ShouldCreateExpressRentalAndDecrementStock() throws Exception {
        Channel channel = mock(Channel.class);
        Map<String, Object> event = Map.of(
                "orderId", 200L,
                "userId", "cliente@smartrent.cl",
                "orderType", "EXPRESS",
                "items", List.of(Map.of("machineId", 3L, "machineName", "Rodillo", "dailyPrice", 85000.0))
        );

        listener.onOrderCreated(event, channel, 7L);

        ArgumentCaptor<Rental> captor = ArgumentCaptor.forClass(Rental.class);
        verify(rentalService, times(1)).createExpressRental(captor.capture());
        verify(rentalService, never()).createRental(any());
        verify(channel).basicAck(7L, false);
        assertEquals(3L, captor.getValue().getMachineId());
    }
}
