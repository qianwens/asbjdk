package com.awsomeasb;

/**
 * Callback interface for handling consumer cancellation (RabbitMQ-style).
 */
@FunctionalInterface
public interface CancelCallback {
    /**
     * Called when a consumer is cancelled.
     *
     * @param consumerTag the consumer tag associated with the consumer
     * @throws Exception if an error occurs during cancellation
     */
    void handle(String consumerTag) throws Exception;
}
