package com.smartrent.notify.config;

/**
 * Constantes centralizadas de topología RabbitMQ (colas, DLQs, exchanges direct/topic y routing keys).
 * Los beans Spring AMQP se declaran en clases @Configuration separadas:
 * {@link RabbitExchangeConfig}, {@link RabbitQueueConfig} y {@link RabbitBindingConfig}.
 */
public final class RabbitMQConfig {

    private RabbitMQConfig() {
    }

    // Colas de trabajo
    public static final String QUEUE_EMAIL = "q.cmd.email";
    public static final String QUEUE_PREP = "q.cmd.prep";
    public static final String QUEUE_ORDER_CREATED = "q.rentals.order.created";

    // Dead Letter Queues (3 colas con DLQ)
    public static final String QUEUE_EMAIL_DLQ = "q.cmd.email.dlq";
    public static final String QUEUE_PREP_DLQ = "q.cmd.prep.dlq";
    public static final String QUEUE_ORDER_CREATED_DLQ = "q.rentals.order.created.dlq";

    // Exchanges (Direct y Topic)
    public static final String EXCHANGE_NOTIFY = "x.notify";
    public static final String EXCHANGE_CMD_DIRECT = "cmd.direct";
    public static final String EXCHANGE_SMARTRENT = "smartrent.exchange";
    public static final String EXCHANGE_SMARTRENT_TOPIC = "smartrent.topic";

    // Routing Keys Direct
    public static final String ROUTING_KEY_EMAIL = "email";
    public static final String ROUTING_KEY_PREP = "prep";
    public static final String ROUTING_KEY_CMD_EMAIL = "email.send";
    public static final String ROUTING_KEY_ORDER_CREATED = "order.created";
    public static final String ROUTING_KEY_CHECKOUT = "smartrent.routing.checkout";

    // Routing Keys Topic (patrones wildcard)
    public static final String TOPIC_PATTERN_EMAIL = "email.#";
    public static final String TOPIC_PATTERN_PREP = "prep.#";
    public static final String TOPIC_PATTERN_ORDER = "order.#";
}
