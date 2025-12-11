package com.awsomeasb;

import java.util.HashMap;
import java.util.Map;

public class MainExample {
    public static void main(String[] args) {
        // Configuration - Replace with your actual connection string and queue name
        String connectionString = System.getenv("AZURE_SERVICEBUS_CONNECTION_STRING");
        String queueName = System.getenv("AZURE_SERVICEBUS_QUEUE_NAME");
        
        // Provide defaults or instructions if environment variables are not set
        if (connectionString == null || connectionString.isEmpty()) {
            System.err.println("Please set AZURE_SERVICEBUS_CONNECTION_STRING environment variable");
            System.err.println("Example: Endpoint=sb://<namespace>.servicebus.windows.net/;SharedAccessKeyName=<key-name>;SharedAccessKey=<key>");
            return;
        }
        
        if (queueName == null || queueName.isEmpty()) {
            queueName = "myqueue"; // default queue name
            System.out.println("Using default queue name: " + queueName);
        }
        
        // Create the AwsomeMQ client (RabbitMQ-style API with Azure Service Bus backend)
        try (AwsomeMQClient client = new AwsomeMQClient(connectionString, queueName)) {
            
            // Example 1: Publish messages (RabbitMQ basicPublish style)
            System.out.println("\n=== Publishing Messages ===");
            
            // Simple message
            client.basicPublish(queueName, "Hello from AwsomeMQ!".getBytes());
            System.out.println("Published: Hello from AwsomeMQ!");
            
            // Message with properties
            Map<String, Object> properties = new HashMap<>();
            properties.put("priority", "high");
            properties.put("timestamp", System.currentTimeMillis());
            properties.put("sender", "AwsomeMQ-SDK");
            
            client.basicPublish(queueName, properties, "Message with properties".getBytes());
            System.out.println("Published: Message with properties");
            
            // Publish a few more messages
            for (int i = 1; i <= 3; i++) {
                String message = "Test message #" + i;
                client.basicPublish(queueName, message.getBytes());
                System.out.println("Published: " + message);
            }
            
            // Example 2: Consume messages with callback (RabbitMQ basicConsume style)
            System.out.println("\n=== Starting Message Consumer ===");
            
            // Define the delivery callback (called when a message arrives)
            DeliverCallback deliverCallback = (consumerTag, delivery) -> {
                String message = delivery.getBodyAsString();
                System.out.println("\n[" + consumerTag + "] Received message: " + message);
                System.out.println("  Message ID: " + delivery.getMessageId());
                System.out.println("  Delivery Count: " + delivery.getDeliveryCount());
                
                // Access custom properties
                Map<String, Object> props = delivery.getProperties();
                if (props != null && !props.isEmpty()) {
                    System.out.println("  Properties: " + props);
                }
                
                // Simulate some processing
                Thread.sleep(100);
                
                System.out.println("  Processing completed!");
            };
            
            // Define the cancel callback (called when consumer is cancelled)
            CancelCallback cancelCallback = (consumerTag) -> {
                System.out.println("\n[" + consumerTag + "] Consumer was cancelled");
            };
            
            // Start consuming with auto-acknowledgment
            String consumerTag = client.basicConsume(
                queueName, 
                true,  // autoAck = true (automatically acknowledge messages)
                deliverCallback,
                cancelCallback
            );
            
            System.out.println("Consumer started with tag: " + consumerTag);
            System.out.println("Waiting for messages... (Press Ctrl+C to exit)");
            
            // Keep the application running to receive messages
            Thread.sleep(30000); // Run for 30 seconds
            
            // Cancel the consumer
            System.out.println("\n=== Stopping Consumer ===");
            client.basicCancel(consumerTag);
            
            System.out.println("\n=== Demo completed successfully ===");
            
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
