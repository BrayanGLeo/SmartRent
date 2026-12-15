package com.smartrent.notify.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitBindingConfig {

    @Bean
    public Binding emailBinding(Queue emailQueue, DirectExchange notifyExchange) {
        return BindingBuilder.bind(emailQueue).to(notifyExchange).with(RabbitMQConfig.ROUTING_KEY_EMAIL);
    }

    @Bean
    public Binding prepBinding(Queue prepQueue, DirectExchange notifyExchange) {
        return BindingBuilder.bind(prepQueue).to(notifyExchange).with(RabbitMQConfig.ROUTING_KEY_PREP);
    }

    @Bean
    public Binding cmdEmailBinding(Queue emailQueue, DirectExchange cmdDirectExchange) {
        return BindingBuilder.bind(emailQueue).to(cmdDirectExchange).with(RabbitMQConfig.ROUTING_KEY_CMD_EMAIL);
    }

    @Bean
    public Binding orderCreatedEmailBinding(Queue emailQueue, DirectExchange smartrentExchange) {
        return BindingBuilder.bind(emailQueue).to(smartrentExchange).with(RabbitMQConfig.ROUTING_KEY_ORDER_CREATED);
    }

    @Bean
    public Binding orderCreatedRentalsBinding(Queue orderCreatedQueue, DirectExchange smartrentExchange) {
        return BindingBuilder.bind(orderCreatedQueue).to(smartrentExchange).with(RabbitMQConfig.ROUTING_KEY_ORDER_CREATED);
    }

    @Bean
    public Binding checkoutRoutingBinding(Queue emailQueue, DirectExchange smartrentExchange) {
        return BindingBuilder.bind(emailQueue).to(smartrentExchange).with(RabbitMQConfig.ROUTING_KEY_CHECKOUT);
    }

    @Bean
    public Binding topicEmailBinding(Queue emailQueue, TopicExchange smartrentTopicExchange) {
        return BindingBuilder.bind(emailQueue).to(smartrentTopicExchange).with(RabbitMQConfig.TOPIC_PATTERN_EMAIL);
    }

    @Bean
    public Binding topicPrepBinding(Queue prepQueue, TopicExchange smartrentTopicExchange) {
        return BindingBuilder.bind(prepQueue).to(smartrentTopicExchange).with(RabbitMQConfig.TOPIC_PATTERN_PREP);
    }

    @Bean
    public Binding topicOrderBinding(Queue orderCreatedQueue, TopicExchange smartrentTopicExchange) {
        return BindingBuilder.bind(orderCreatedQueue).to(smartrentTopicExchange).with(RabbitMQConfig.TOPIC_PATTERN_ORDER);
    }
}
