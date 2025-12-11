package com.awsomeasb;

import java.util.HashMap;
import java.util.Map;

/**
 * Example showing how to use AwsomeMQ with Managed Identity authentication.
 * This will automatically use your local Azure CLI credentials for development.
 */
public class MainExampleManagedIdentity {
    public static void main(String[] args) {
        // Configuration for Managed Identity
        String namespace = System.getenv("AZURE_SERVICEBUS_NAMESPACE");
        String queueName = System.getenv("AZURE_SERVICEBUS_QUEUE_NAME");
        
        // Provide defaults or instructions if environment variables are not set
        if (namespace == null || namespace.isEmpty()) {
            System.err.println("Please set AZURE_SERVICEBUS_NAMESPACE environment variable");
            System.err.println("Example: myservicebus.servicebus.windows.net");
            System.err.println("\nMake sure you're logged in with Azure CLI:");
            System.err.println("  az login");
            System.err.println("  az account set --subscription <subscription-id>");
            return;
        }
        
        if (queueName == null || queueName.isEmpty()) {
            queueName = "myqueue"; // default queue name
            System.out.println("Using default queue name: " + queueName);
        }
        
        System.out.println("Using Managed Identity authentication...");
        System.out.println("Namespace: " + namespace);
        System.out.println("Queue: " + queueName);
        
        // Create the AwsomeMQ client with Managed Identity (DefaultAzureCredential)
        try (AwsomeMQClient client = new AwsomeMQClient(namespace, queueName, null)) {
            
            // Example 1: Publish messages
            System.out.println("\n=== Publishing Messages ===");
            
            client.basicPublish(queueName, "Hello from AwsomeMQ with Managed Identity!".getBytes());
            System.out.println("Published: Hello from AwsomeMQ with Managed Identity!");
            
            // Message with properties
            Map<String, Object> properties = new HashMap<>();
            properties.put("auth", "managed-identity");
            properties.put("timestamp", System.currentTimeMillis());
            
            client.basicPublish(queueName, properties, "Secure message via Managed Identity".getBytes());
            System.out.println("Published: Secure message via Managed Identity");
            
            // Example 2: Consume messages with callback
            System.out.println("\n=== Starting Message Consumer ===");
            
            DeliverCallback deliverCallback = (consumerTag, delivery) -> {
                String message = delivery.getBodyAsString();
                System.out.println("\n[" + consumerTag + "] Received: " + message);
                System.out.println("  Message ID: " + delivery.getMessageId());
                
                Map<String, Object> props = delivery.getProperties();
                if (props != null && !props.isEmpty()) {
                    System.out.println("  Properties: " + props);
                }
                
                System.out.println("  Processing completed!");
            };
            
            CancelCallback cancelCallback = (consumerTag) -> {
                System.out.println("\n[" + consumerTag + "] Consumer was cancelled");
            };
            
            String consumerTag = client.basicConsume(
                queueName, 
                true,
                deliverCallback,
                cancelCallback
            );
            
            System.out.println("Consumer started with tag: " + consumerTag);
            System.out.println("Waiting for messages... (will run for 30 seconds)");
            
            Thread.sleep(30000);
            
            System.out.println("\n=== Stopping Consumer ===");
            client.basicCancel(consumerTag);
            
            System.out.println("\n=== Demo completed successfully ===");
            
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.err.println("\nTroubleshooting:");
            System.err.println("1. Make sure you're logged in: az login");
            System.err.println("2. Verify you have permissions to the Service Bus namespace");
            System.err.println("3. Required roles: Azure Service Bus Data Sender, Azure Service Bus Data Receiver");
        }
    }
}
