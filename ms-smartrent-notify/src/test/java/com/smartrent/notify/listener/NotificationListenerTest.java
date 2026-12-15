package com.smartrent.notify.listener;

import com.rabbitmq.client.Channel;
import com.smartrent.notify.config.RabbitMQConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class NotificationListenerTest {

    private NotificationListener notificationListener;
    private DlqNotificationListener dlqListener;
    private Channel channel;

    @BeforeEach
    void setUp() {
        notificationListener = new NotificationListener();
        dlqListener = new DlqNotificationListener();
        channel = mock(Channel.class);
    }

    @Test
    void processEmail_validPayload_sendsManualAck() throws Exception {
        String message = "{\"rentalId\":15,\"userEmail\":\"cliente@smartrent.cl\",\"status\":\"APROBADO\"}";
        notificationListener.processEmail(message, channel, 10L);

        verify(channel).basicAck(10L, false);
        assertTrue(notificationListener.buildEmailSummary(message).contains("aprobado"));
    }

    @Test
    void processEmail_simulatedErrorOrBlank_sendsManualNackToDlq() throws Exception {
        notificationListener.processEmail("{\"action\":\"SIMULATE_ERROR\"}", channel, 11L);
        verify(channel).basicNack(11L, false, false);

        notificationListener.processEmail("   ", channel, 12L);
        verify(channel).basicNack(12L, false, false);
    }

    @Test
    void buildEmailSummary_handlesOrderCreatedAndCartCheckoutEvents() {
        String expressOrder = "{\"orderId\":42,\"userId\":\"oid-1\",\"orderType\":\"EXPRESS\"}";
        String quoteOrder = "{\"orderId\":43,\"userId\":\"oid-2\",\"orderType\":\"QUOTE\"}";
        String cartCheckout = "{\"userId\":\"oid-3\",\"type\":\"quote\",\"items\":[{\"machineId\":1}]}";

        assertTrue(notificationListener.buildEmailSummary(expressOrder).contains("Orden express #42"));
        assertTrue(notificationListener.buildEmailSummary(quoteOrder).contains("Cotización #43"));
        assertTrue(notificationListener.buildEmailSummary(cartCheckout).contains("Checkout de carrito (quote)"));
    }

    @Test
    void processPrep_handlesAckAndNackToDlq() throws Exception {
        String jsonPrep = "{\"rentalId\":7,\"machineId\":3,\"action\":\"print.ticket\"}";
        notificationListener.processPrep(jsonPrep, channel, 20L);
        verify(channel).basicAck(20L, false);
        assertTrue(notificationListener.buildPrepSummary(jsonPrep).contains("arriendo #7"));

        notificationListener.processPrep("FORCE_DLQ", channel, 21L);
        verify(channel).basicNack(21L, false, false);
    }

    @Test
    void dlqListener_logsAndAcksDeadLetterMessages() throws Exception {
        dlqListener.onDeadLetterMessage("{\"failed\":true}", channel, 30L, RabbitMQConfig.QUEUE_EMAIL_DLQ);
        verify(channel).basicAck(30L, false);
    }
}
