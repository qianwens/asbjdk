package com.awsomeasb;

import com.azure.messaging.servicebus.ServiceBusReceivedMessage;

import java.util.Map;

/**
 * Represents a message delivery (RabbitMQ-style wrapper around Azure Service Bus message).
 */
public class Delivery {
    private final ServiceBusReceivedMessage message;
    private final byte[] body;
    private final Map<String, Object> properties;

    public Delivery(ServiceBusReceivedMessage message) {
        this.message = message;
        this.body = message.getBody().toBytes();
        this.properties = message.getApplicationProperties();
    }

    /**
     * Gets the message body as a byte array.
     *
     * @return the message body
     */
    public byte[] getBody() {
        return body;
    }

    /**
     * Gets the message body as a string.
     *
     * @return the message body as string
     */
    public String getBodyAsString() {
        return new String(body);
    }

    /**
     * Gets the message properties.
     *
     * @return the application properties
     */
    public Map<String, Object> getProperties() {
        return properties;
    }

    /**
     * Gets the underlying Azure Service Bus message.
     *
     * @return the ServiceBusReceivedMessage
     */
    public ServiceBusReceivedMessage getUnderlyingMessage() {
        return message;
    }

    /**
     * Gets the message ID.
     *
     * @return the message ID
     */
    public String getMessageId() {
        return message.getMessageId();
    }

    /**
     * Gets the delivery count.
     *
     * @return the delivery count
     */
    public long getDeliveryCount() {
        return message.getDeliveryCount();
    }
}
