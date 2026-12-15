package com.smartrent.notify.listener;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationListenerTest {

    private NotificationListener notificationListener;

    @BeforeEach
    void setUp() {
        notificationListener = new NotificationListener();
    }

    @Test
    void processEmail_handlesPlainTextFallback() {
        String message = "test email payload";
        assertDoesNotThrow(() -> notificationListener.processEmail(message));
        assertTrue(notificationListener.buildEmailSummary(message).contains("Notificación general"));
    }

    @Test
    void buildEmailSummary_handlesRentalStatusEvents() {
        String approved = "{\"rentalId\":15,\"userEmail\":\"cliente@smartrent.cl\",\"status\":\"APROBADO\"}";
        String returned = "{\"rentalId\":15,\"userEmail\":\"cliente@smartrent.cl\",\"status\":\"DEVUELTO\"}";
        String cancelled = "{\"rentalId\":15,\"userEmail\":\"cliente@smartrent.cl\",\"status\":\"CANCELADO\"}";

        assertTrue(notificationListener.buildEmailSummary(approved).contains("aprobado"));
        assertTrue(notificationListener.buildEmailSummary(approved).contains("cliente@smartrent.cl"));
        assertTrue(notificationListener.buildEmailSummary(returned).contains("Devolución confirmada"));
        assertTrue(notificationListener.buildEmailSummary(cancelled).contains("cancelado"));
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
    void processPrep_handlesJsonAndPlainText() {
        String jsonPrep = "{\"rentalId\":7,\"machineId\":3,\"action\":\"print.ticket\"}";
        assertDoesNotThrow(() -> notificationListener.processPrep(jsonPrep));
        assertTrue(notificationListener.buildPrepSummary(jsonPrep).contains("arriendo #7"));
        assertTrue(notificationListener.buildPrepSummary(jsonPrep).contains("máquina #3"));

        assertDoesNotThrow(() -> notificationListener.processPrep("plain prep payload"));
        assertTrue(notificationListener.buildPrepSummary("plain prep payload").contains("ticket de picking"));
    }
}
