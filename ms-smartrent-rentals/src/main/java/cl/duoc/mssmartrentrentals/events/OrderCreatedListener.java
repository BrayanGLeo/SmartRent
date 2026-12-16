package cl.duoc.mssmartrentrentals.events;

import cl.duoc.mssmartrentrentals.config.RabbitMQConfig;
import cl.duoc.mssmartrentrentals.entities.Rental;
import cl.duoc.mssmartrentrentals.services.RentalService;
import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@Component
public class OrderCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(OrderCreatedListener.class);
    private final RentalService rentalService;

    public OrderCreatedListener(RentalService rentalService) {
        this.rentalService = rentalService;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_ORDER_CREATED)
    public void onOrderCreated(
            Map<String, Object> event,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            if (event == null || event.isEmpty()) {
                throw new IllegalArgumentException("Evento order.created nulo o vacío");
            }
            if ("true".equalsIgnoreCase(String.valueOf(event.get("simulateError")))) {
                throw new IllegalStateException("Fallo controlado en order.created para prueba de DLQ");
            }

            String userId = event.get("userId") != null ? event.get("userId").toString() : "unknown@user.com";
            Object rawType = event.get("orderType") != null ? event.get("orderType") : event.get("type");
            boolean isExpress = rawType != null && "EXPRESS".equalsIgnoreCase(rawType.toString().trim());
            Object itemsObj = event.get("items");
            LocalDate today = LocalDate.now(ZoneId.systemDefault());

            if (itemsObj instanceof List<?> items && !items.isEmpty()) {
                for (Object itemObj : items) {
                    Long machineId = extractMachineId(itemObj);
                    createRentalForMachine(userId, machineId, today, isExpress);
                }
            } else {
                createRentalForMachine(userId, 1L, today, isExpress);
            }

            if (channel != null) {
                channel.basicAck(deliveryTag, false);
            }
        } catch (Exception ex) {
            log.error("[NACK -> DLQ] Error procesando evento order.created (tag={}): {}", deliveryTag, ex.getMessage());
            if (channel != null) {
                channel.basicNack(deliveryTag, false, false);
            }
        }
    }

    private void createRentalForMachine(String userId, Long machineId, LocalDate startDate, boolean isExpress) {
        Rental rental = new Rental();
        rental.setUserId(userId);
        rental.setMachineId(machineId != null ? machineId : 1L);
        rental.setStartDate(startDate);
        rental.setEndDate(startDate.plusDays(7));
        Rental created = isExpress
                ? rentalService.createExpressRental(rental)
                : rentalService.createRental(rental);
        log.info("[ACK] Arriendo {} creado desde Checkout: id={}, machineId={}, userId={}",
                isExpress ? "EXPRESS" : "QUOTE",
                created != null ? created.getId() : null, machineId, userId);
    }

    private static Long extractMachineId(Object itemObj) {
        if (itemObj instanceof Map<?, ?> itemMap) {
            Object rawId = itemMap.get("machineId");
            if (rawId instanceof Number num) {
                return num.longValue();
            }
            if (rawId != null) {
                try {
                    return Long.parseLong(rawId.toString());
                } catch (NumberFormatException ignored) {
                    return 1L;
                }
            }
        }
        return 1L;
    }
}
