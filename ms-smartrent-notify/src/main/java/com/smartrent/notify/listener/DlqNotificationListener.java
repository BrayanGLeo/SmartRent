package com.smartrent.notify.listener;

import com.rabbitmq.client.Channel;
import com.smartrent.notify.config.RabbitMQConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class DlqNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(DlqNotificationListener.class);

    @RabbitListener(
            queues = {
                    RabbitMQConfig.QUEUE_EMAIL_DLQ,
                    RabbitMQConfig.QUEUE_PREP_DLQ,
                    RabbitMQConfig.QUEUE_ORDER_CREATED_DLQ
            },
            autoStartup = "${smartrent.rabbit.dlq-listener.enabled:true}"
    )
    public void onDeadLetterMessage(
            String message,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag,
            @Header(AmqpHeaders.CONSUMER_QUEUE) String queueName) throws IOException {
        log.error("[DLQ-LOG] Mensaje no entregado registrado desde cola={} (tag={}) | Payload: {}",
                queueName, deliveryTag, message);
        if (channel != null) {
            channel.basicAck(deliveryTag, false);
        }
    }
}
