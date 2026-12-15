package com.smartrent.notify.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitQueueConfig {

    @Bean
    public Queue emailQueue() {
        return QueueBuilder.durable(RabbitMQConfig.QUEUE_EMAIL)
                .withArgument("x-dead-letter-exchange", "")
                .withArgument("x-dead-letter-routing-key", RabbitMQConfig.QUEUE_EMAIL_DLQ)
                .build();
    }

    @Bean
    public Queue prepQueue() {
        return QueueBuilder.durable(RabbitMQConfig.QUEUE_PREP)
                .withArgument("x-dead-letter-exchange", "")
                .withArgument("x-dead-letter-routing-key", RabbitMQConfig.QUEUE_PREP_DLQ)
                .build();
    }

    @Bean
    public Queue orderCreatedQueue() {
        return QueueBuilder.durable(RabbitMQConfig.QUEUE_ORDER_CREATED)
                .withArgument("x-dead-letter-exchange", "")
                .withArgument("x-dead-letter-routing-key", RabbitMQConfig.QUEUE_ORDER_CREATED_DLQ)
                .build();
    }

    @Bean
    public Queue emailDlqQueue() {
        return QueueBuilder.durable(RabbitMQConfig.QUEUE_EMAIL_DLQ).build();
    }

    @Bean
    public Queue prepDlqQueue() {
        return QueueBuilder.durable(RabbitMQConfig.QUEUE_PREP_DLQ).build();
    }

    @Bean
    public Queue orderCreatedDlqQueue() {
        return QueueBuilder.durable(RabbitMQConfig.QUEUE_ORDER_CREATED_DLQ).build();
    }
}
