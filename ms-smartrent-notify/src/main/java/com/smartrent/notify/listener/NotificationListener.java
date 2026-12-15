package com.smartrent.notify.listener;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import com.smartrent.notify.config.RabbitMQConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;

@Component
public class NotificationListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationListener.class);
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    private final ObjectMapper objectMapper;

    public NotificationListener() {
        this(new ObjectMapper());
    }

    @Autowired
    public NotificationListener(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_EMAIL)
    public void processEmail(
            String message,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            validateMessage(message);
            String summary = buildEmailSummary(message);
            log.info("[ACK] Notificación de correo procesada -> {} | Payload: {}", summary, message);
            if (channel != null) {
                channel.basicAck(deliveryTag, false);
            }
        } catch (Exception ex) {
            log.error("[NACK -> DLQ] Error procesando correo en {} (tag={}): {} | Payload: {}",
                    RabbitMQConfig.QUEUE_EMAIL, deliveryTag, ex.getMessage(), message);
            if (channel != null) {
                channel.basicNack(deliveryTag, false, false);
            }
        }
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_PREP)
    public void processPrep(
            String message,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            validateMessage(message);
            String summary = buildPrepSummary(message);
            log.info("[ACK] Ticket de picking procesado -> {} | Payload: {}", summary, message);
            if (channel != null) {
                channel.basicAck(deliveryTag, false);
            }
        } catch (Exception ex) {
            log.error("[NACK -> DLQ] Error procesando picking en {} (tag={}): {} | Payload: {}",
                    RabbitMQConfig.QUEUE_PREP, deliveryTag, ex.getMessage(), message);
            if (channel != null) {
                channel.basicNack(deliveryTag, false, false);
            }
        }
    }

    private void validateMessage(String message) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Mensaje vacío o nulo recibido en cola de trabajo");
        }
        String upper = message.toUpperCase(Locale.ROOT);
        if (upper.contains("SIMULATE_ERROR") || upper.contains("FORCE_DLQ")) {
            throw new IllegalStateException("Fallo controlado solicitado para demostración de DLQ");
        }
    }

    String buildEmailSummary(String message) {
        Map<String, Object> payload = parseJson(message);
        if (payload == null) {
            return "Notificación general enviada";
        }

        if (payload.containsKey("orderId")) {
            String orderType = stringValue(payload.get("orderType"), stringValue(payload.get("type"), "EXPRESS"));
            String recipient = stringValue(payload.get("userId"), stringValue(payload.get("name"), "cliente"));
            String orderId = String.valueOf(payload.get("orderId"));
            if ("QUOTE".equalsIgnoreCase(orderType)) {
                return "Cotización #" + orderId + " registrada para " + recipient;
            }
            return "Orden express #" + orderId + " confirmada para " + recipient;
        }

        if (payload.containsKey("status")) {
            String status = stringValue(payload.get("status"), "").toUpperCase(Locale.ROOT);
            String recipient = stringValue(payload.get("userEmail"), stringValue(payload.get("userId"), "cliente"));
            String rentalId = stringValue(payload.get("rentalId"), "N/A");
            return switch (status) {
                case "APROBADO" -> "Arriendo #" + rentalId + " aprobado para " + recipient;
                case "DEVUELTO" -> "Devolución confirmada del arriendo #" + rentalId + " para " + recipient;
                case "CANCELADO" -> "Arriendo #" + rentalId + " cancelado para " + recipient;
                default -> "Actualización de estado (" + status + ") del arriendo #" + rentalId + " para " + recipient;
            };
        }

        if (payload.containsKey("items")) {
            String checkoutType = stringValue(payload.get("type"), stringValue(payload.get("checkoutType"), "express"));
            String recipient = stringValue(payload.get("userId"), "cliente");
            return "Checkout de carrito (" + checkoutType + ") iniciado por " + recipient;
        }

        return "Notificación general enviada";
    }

    String buildPrepSummary(String message) {
        Map<String, Object> payload = parseJson(message);
        if (payload == null) {
            return "Imprimiendo ticket de picking para bodega";
        }
        String rentalId = stringValue(payload.get("rentalId"), "N/A");
        String machineId = stringValue(payload.get("machineId"), "N/A");
        return "Ticket de picking generado para arriendo #" + rentalId + " (máquina #" + machineId + ")";
    }

    private Map<String, Object> parseJson(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(raw, MAP_TYPE);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String stringValue(Object value, String fallback) {
        if (value == null) {
            return fallback;
        }
        String text = value.toString().trim();
        return text.isEmpty() ? fallback : text;
    }
}
