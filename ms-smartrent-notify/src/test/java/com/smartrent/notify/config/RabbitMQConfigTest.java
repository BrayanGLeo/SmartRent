package com.smartrent.notify.config;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class RabbitMQConfigTest {

    private final RabbitQueueConfig queueConfig = new RabbitQueueConfig();
    private final RabbitExchangeConfig exchangeConfig = new RabbitExchangeConfig();
    private final RabbitBindingConfig bindingConfig = new RabbitBindingConfig();

    @Test
    void testQueuesAndDlqs() {
        Queue emailQueue = queueConfig.emailQueue();
        assertNotNull(emailQueue);
        assertEquals(RabbitMQConfig.QUEUE_EMAIL, emailQueue.getName());
        assertEquals(RabbitMQConfig.QUEUE_EMAIL_DLQ, emailQueue.getArguments().get("x-dead-letter-routing-key"));

        Queue prepQueue = queueConfig.prepQueue();
        assertNotNull(prepQueue);
        assertEquals(RabbitMQConfig.QUEUE_PREP, prepQueue.getName());
        assertEquals(RabbitMQConfig.QUEUE_PREP_DLQ, prepQueue.getArguments().get("x-dead-letter-routing-key"));

        Queue orderQueue = queueConfig.orderCreatedQueue();
        assertNotNull(orderQueue);
        assertEquals(RabbitMQConfig.QUEUE_ORDER_CREATED, orderQueue.getName());
        assertEquals(RabbitMQConfig.QUEUE_ORDER_CREATED_DLQ, orderQueue.getArguments().get("x-dead-letter-routing-key"));

        assertEquals(RabbitMQConfig.QUEUE_EMAIL_DLQ, queueConfig.emailDlqQueue().getName());
        assertEquals(RabbitMQConfig.QUEUE_PREP_DLQ, queueConfig.prepDlqQueue().getName());
        assertEquals(RabbitMQConfig.QUEUE_ORDER_CREATED_DLQ, queueConfig.orderCreatedDlqQueue().getName());
    }

    @Test
    void testDirectAndTopicExchangesAndBindings() {
        DirectExchange notifyEx = exchangeConfig.notifyExchange();
        DirectExchange cmdEx = exchangeConfig.cmdDirectExchange();
        DirectExchange smartrentEx = exchangeConfig.smartrentExchange();
        TopicExchange topicEx = exchangeConfig.smartrentTopicExchange();

        assertEquals(RabbitMQConfig.EXCHANGE_NOTIFY, notifyEx.getName());
        assertEquals(RabbitMQConfig.EXCHANGE_CMD_DIRECT, cmdEx.getName());
        assertEquals(RabbitMQConfig.EXCHANGE_SMARTRENT, smartrentEx.getName());
        assertEquals(RabbitMQConfig.EXCHANGE_SMARTRENT_TOPIC, topicEx.getName());

        Binding emailB = bindingConfig.emailBinding(queueConfig.emailQueue(), notifyEx);
        Binding prepB = bindingConfig.prepBinding(queueConfig.prepQueue(), notifyEx);
        Binding cmdB = bindingConfig.cmdEmailBinding(queueConfig.emailQueue(), cmdEx);
        Binding orderEmailB = bindingConfig.orderCreatedEmailBinding(queueConfig.emailQueue(), smartrentEx);
        Binding orderRentalsB = bindingConfig.orderCreatedRentalsBinding(queueConfig.orderCreatedQueue(), smartrentEx);
        Binding checkoutB = bindingConfig.checkoutRoutingBinding(queueConfig.emailQueue(), smartrentEx);
        Binding topicEmailB = bindingConfig.topicEmailBinding(queueConfig.emailQueue(), topicEx);
        Binding topicPrepB = bindingConfig.topicPrepBinding(queueConfig.prepQueue(), topicEx);
        Binding topicOrderB = bindingConfig.topicOrderBinding(queueConfig.orderCreatedQueue(), topicEx);

        assertEquals(RabbitMQConfig.ROUTING_KEY_EMAIL, emailB.getRoutingKey());
        assertEquals(RabbitMQConfig.ROUTING_KEY_PREP, prepB.getRoutingKey());
        assertEquals(RabbitMQConfig.ROUTING_KEY_CMD_EMAIL, cmdB.getRoutingKey());
        assertEquals(RabbitMQConfig.ROUTING_KEY_ORDER_CREATED, orderEmailB.getRoutingKey());
        assertEquals(RabbitMQConfig.ROUTING_KEY_ORDER_CREATED, orderRentalsB.getRoutingKey());
        assertEquals(RabbitMQConfig.ROUTING_KEY_CHECKOUT, checkoutB.getRoutingKey());
        assertEquals(RabbitMQConfig.TOPIC_PATTERN_EMAIL, topicEmailB.getRoutingKey());
        assertEquals(RabbitMQConfig.TOPIC_PATTERN_PREP, topicPrepB.getRoutingKey());
        assertEquals(RabbitMQConfig.TOPIC_PATTERN_ORDER, topicOrderB.getRoutingKey());
    }
}
