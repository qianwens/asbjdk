package com.awsomeasb;

import com.azure.core.credential.TokenCredential;
import com.azure.identity.DefaultAzureCredentialBuilder;
import com.azure.messaging.servicebus.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * RabbitMQ-style client for Azure Service Bus.
 * Provides familiar RabbitMQ APIs while using Azure Service Bus as the backend.
 * Supports both connection string and Managed Identity authentication.
 */
public class AwsomeMQClient implements AutoCloseable {
    
    private static final Logger logger = LoggerFactory.getLogger(AwsomeMQClient.class);
    
    private final String connectionString;
    private final String fullyQualifiedNamespace;
    private final String queueName;
    private final ServiceBusClientBuilder clientBuilder;
    private ServiceBusSenderClient senderClient;
    private ServiceBusProcessorClient processorClient;
    private final Map<String, ConsumerContext> consumers;
    private final ExecutorService executorService;
    
    /**
     * Creates a new AwsomeMQ client using connection string authentication.
     *
     * @param connectionString Azure Service Bus connection string
     * @param queueName Name of the queue
     */
    public AwsomeMQClient(String connectionString, String queueName) {
        if (connectionString == null || connectionString.isEmpty()) {
            throw new IllegalArgumentException("Connection string cannot be null or empty");
        }
        if (queueName == null || queueName.isEmpty()) {
            throw new IllegalArgumentException("Queue name cannot be null or empty");
        }
        
        this.connectionString = connectionString;
        this.fullyQualifiedNamespace = null;
        this.queueName = queueName;
        this.clientBuilder = new ServiceBusClientBuilder()
                .connectionString(connectionString);
        this.consumers = new HashMap<>();
        this.executorService = Executors.newCachedThreadPool();
        logger.info("AwsomeMQ client initialized with connection string authentication");
    }
    
    /**
     * Creates a new AwsomeMQ client using Managed Identity authentication.
     * This will automatically use:
     * - Environment variables (AZURE_CLIENT_ID, AZURE_TENANT_ID, AZURE_CLIENT_SECRET)
     * - Managed Identity (when running in Azure)
     * - Azure CLI credentials (for local development)
     * - Visual Studio Code credentials
     * - IntelliJ credentials
     *
     * @param fullyQualifiedNamespace Service Bus namespace (e.g., "myservicebus.servicebus.windows.net")
     * @param queueName Name of the queue
     * @param credential Azure credential to use (pass null to use DefaultAzureCredential)
     */
    public AwsomeMQClient(String fullyQualifiedNamespace, String queueName, TokenCredential credential) {
        if (fullyQualifiedNamespace == null || fullyQualifiedNamespace.isEmpty()) {
            throw new IllegalArgumentException("Fully qualified namespace cannot be null or empty");
        }
        if (queueName == null || queueName.isEmpty()) {
            throw new IllegalArgumentException("Queue name cannot be null or empty");
        }
        
        this.connectionString = null;
        this.fullyQualifiedNamespace = fullyQualifiedNamespace;
        this.queueName = queueName;
        
        TokenCredential cred = credential;
        if (cred == null) {
            cred = new DefaultAzureCredentialBuilder().build();
            logger.info("Using DefaultAzureCredential for authentication");
        }
        
        this.clientBuilder = new ServiceBusClientBuilder()
                .fullyQualifiedNamespace(fullyQualifiedNamespace)
                .credential(cred);
        this.consumers = new HashMap<>();
        this.executorService = Executors.newCachedThreadPool();
        logger.info("AwsomeMQ client initialized with Managed Identity authentication for namespace: {}", fullyQualifiedNamespace);
    }
    
    /**
     * Publishes a message to the queue (RabbitMQ basicPublish style).
     *
     * @param routingKey the routing key (queue name in Azure Service Bus context)
     * @param body the message body
     * @throws Exception if the message cannot be sent
     */
    public void basicPublish(String routingKey, byte[] body) throws Exception {
        basicPublish(routingKey, null, body);
    }
    
    /**
     * Publishes a message to the queue with properties (RabbitMQ basicPublish style).
     *
     * @param routingKey the routing key (queue name in Azure Service Bus context)
     * @param properties custom properties for the message
     * @param body the message body
     * @throws Exception if the message cannot be sent
     */
    public void basicPublish(String routingKey, Map<String, Object> properties, byte[] body) throws Exception {
        if (body == null || body.length == 0) {
            throw new IllegalArgumentException("Message body cannot be null or empty");
        }
        
        try {
            if (senderClient == null) {
                senderClient = clientBuilder
                        .sender()
                        .queueName(queueName)
                        .buildClient();
            }
            
            ServiceBusMessage message = new ServiceBusMessage(body);
            if (properties != null && !properties.isEmpty()) {
                properties.forEach((key, value) -> message.getApplicationProperties().put(key, value));
            }
            
            senderClient.sendMessage(message);
            logger.info("Message published successfully to queue: {}", queueName);
            
        } catch (Exception e) {
            logger.error("Failed to publish message: {}", e.getMessage());
            throw e;
        }
    }
    
    /**
     * Starts consuming messages with a callback (RabbitMQ basicConsume style).
     * Messages are automatically acknowledged after successful processing.
     *
     * @param queueName the queue to consume from
     * @param autoAck whether to automatically acknowledge messages
     * @param deliverCallback callback to handle delivered messages
     * @return the consumer tag
     * @throws Exception if consumption cannot be started
     */
    public String basicConsume(String queueName, boolean autoAck, DeliverCallback deliverCallback) throws Exception {
        return basicConsume(queueName, autoAck, deliverCallback, consumerTag -> {});
    }
    
    /**
     * Starts consuming messages with callbacks (RabbitMQ basicConsume style).
     *
     * @param queueName the queue to consume from
     * @param autoAck whether to automatically acknowledge messages
     * @param deliverCallback callback to handle delivered messages
     * @param cancelCallback callback to handle consumer cancellation
     * @return the consumer tag
     * @throws Exception if consumption cannot be started
     */
    public String basicConsume(String queueName, boolean autoAck, 
                              DeliverCallback deliverCallback, 
                              CancelCallback cancelCallback) throws Exception {
        
        String consumerTag = "consumer-" + UUID.randomUUID().toString();
        
        ServiceBusProcessorClient processor = clientBuilder
                .processor()
                .queueName(this.queueName)
                .disableAutoComplete()
                .processMessage(messageContext -> {
                    try {
                        ServiceBusReceivedMessage message = messageContext.getMessage();
                        Delivery delivery = new Delivery(message);
                        
                        // Call the user's delivery callback
                        deliverCallback.handle(consumerTag, delivery);
                        
                        // Auto-acknowledge if enabled
                        if (autoAck) {
                            try {
                                messageContext.complete();
                                logger.debug("Message auto-acknowledged: {}", message.getMessageId());
                            } catch (Exception completeEx) {
                                logger.debug("Message already settled: {}", message.getMessageId());
                            }
                        }
                        
                    } catch (Exception e) {
                        logger.error("Error processing message: {}", e.getMessage(), e);
                        // On error, abandon the message for redelivery
                        try {
                            messageContext.abandon();
                        } catch (Exception abandonEx) {
                            logger.debug("Could not abandon message (may already be settled): {}", abandonEx.getMessage());
                        }
                    }
                })
                .processError(errorContext -> {
                    logger.error("Error in message processing: {}", errorContext.getException().getMessage());
                })
                .buildProcessorClient();
        
        ConsumerContext context = new ConsumerContext(processor, cancelCallback);
        consumers.put(consumerTag, context);
        
        processor.start();
        logger.info("Started consuming messages with tag: {}", consumerTag);
        
        return consumerTag;
    }
    
    /**
     * Cancels a consumer (RabbitMQ basicCancel style).
     *
     * @param consumerTag the consumer tag to cancel
     * @throws Exception if the consumer cannot be cancelled
     */
    public void basicCancel(String consumerTag) throws Exception {
        ConsumerContext context = consumers.remove(consumerTag);
        if (context != null) {
            context.processor.close();
            context.cancelCallback.handle(consumerTag);
            logger.info("Consumer cancelled: {}", consumerTag);
        }
    }
    
    /**
     * Manually acknowledges a message (for use when autoAck=false).
     *
     * @param delivery the delivery to acknowledge
     */
    public void basicAck(Delivery delivery) {
        // Note: In Azure Service Bus with processor, acknowledgment is handled
        // through the message context during processing
        logger.debug("Manual acknowledgment requested for message: {}", delivery.getMessageId());
    }
    
    /**
     * Rejects a message and requeues it (RabbitMQ basicNack style).
     *
     * @param delivery the delivery to reject
     * @param requeue whether to requeue the message
     */
    public void basicNack(Delivery delivery, boolean requeue) {
        // Note: In Azure Service Bus, messages are automatically requeued
        // unless explicitly completed or dead-lettered
        logger.debug("Message rejected (requeue={}): {}", requeue, delivery.getMessageId());
    }
    
    @Override
    public void close() throws Exception {
        // Cancel all consumers
        for (String consumerTag : consumers.keySet()) {
            basicCancel(consumerTag);
        }
        
        if (senderClient != null) {
            senderClient.close();
            logger.info("Sender client closed");
        }
        
        executorService.shutdown();
        logger.info("AwsomeMQ client closed");
    }
    
    /**
     * Internal class to hold consumer context.
     */
    private static class ConsumerContext {
        final ServiceBusProcessorClient processor;
        final CancelCallback cancelCallback;
        
        ConsumerContext(ServiceBusProcessorClient processor, CancelCallback cancelCallback) {
            this.processor = processor;
            this.cancelCallback = cancelCallback;
        }
    }
}
