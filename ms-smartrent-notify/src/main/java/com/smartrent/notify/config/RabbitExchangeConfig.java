package com.smartrent.notify.config;

import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitExchangeConfig {

    @Bean
    public DirectExchange notifyExchange() {
        return new DirectExchange(RabbitMQConfig.EXCHANGE_NOTIFY, true, false);
    }

    @Bean
    public DirectExchange cmdDirectExchange() {
        return new DirectExchange(RabbitMQConfig.EXCHANGE_CMD_DIRECT, true, false);
    }

    @Bean
    public DirectExchange smartrentExchange() {
        return new DirectExchange(RabbitMQConfig.EXCHANGE_SMARTRENT, true, false);
    }

    @Bean
    public TopicExchange smartrentTopicExchange() {
        return new TopicExchange(RabbitMQConfig.EXCHANGE_SMARTRENT_TOPIC, true, false);
    }
}
