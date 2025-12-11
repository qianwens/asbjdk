package com.awsomeasb;

/**
 * Callback interface for handling message delivery (RabbitMQ-style).
 */
@FunctionalInterface
public interface DeliverCallback {
    /**
     * Called when a message is delivered.
     *
     * @param consumerTag the consumer tag associated with the consumer
     * @param delivery the delivered message
     * @throws Exception if an error occurs during message processing
     */
    void handle(String consumerTag, Delivery delivery) throws Exception;
}
