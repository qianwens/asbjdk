# AwsomeMQ - RabbitMQ-Style API for Azure Service Bus

A Java library that provides familiar RabbitMQ-style APIs while using Azure Service Bus as the backend. Perfect for developers who want to use Azure Service Bus with the simplicity and familiarity of RabbitMQ's callback-based API.

## Features

- **RabbitMQ-style API**: `basicPublish`, `basicConsume`, `basicAck`, `basicNack`, `basicCancel`
- **Callback-based message consumption**: Use `DeliverCallback` for async message handling
- **Azure Service Bus backend**: Get the reliability and scalability of Azure Service Bus
- **Auto-acknowledgment support**: Automatically acknowledge messages or manually control acknowledgment
- **Custom message properties**: Attach metadata to messages
- **Automatic resource management**: Implements AutoCloseable
- **Comprehensive logging**: Built-in SLF4J logging

## Prerequisites

- Java 17 or higher
- Maven
- Azure Service Bus namespace and queue

## Setup

1. Add your Azure Service Bus connection details as environment variables:

```bash
$env:AZURE_SERVICEBUS_NAMESPACE="qianwen.servicebus.windows.net"
$env:AZURE_SERVICEBUS_QUEUE_NAME="news"
```

2. Build the project:

```bash
mvn exec:java -Pmanaged-identity
```


## Usage

### Basic Example - Publish and Consume

```java
import com.awsomeasb.AwsomeMQClient;
import com.awsomeasb.DeliverCallback;

// Create client
try (AwsomeMQClient client = new AwsomeMQClient(connectionString, queueName)) {
    
    // Publish a message (RabbitMQ basicPublish style)
    client.basicPublish(queueName, "Hello AwsomeMQ!".getBytes());
    
    // Consume messages with callback (RabbitMQ basicConsume style)
    DeliverCallback callback = (consumerTag, delivery) -> {
        String message = delivery.getBodyAsString();
        System.out.println("Received: " + message);
    };
    
    String consumerTag = client.basicConsume(queueName, true, callback);
    
    // Keep running to receive messages
    Thread.sleep(10000);
    
    // Cancel consumer
    client.basicCancel(consumerTag);
}
```

### Publish with Properties

```java
Map<String, Object> properties = new HashMap<>();
properties.put("priority", "high");
properties.put("timestamp", System.currentTimeMillis());

client.basicPublish(queueName, properties, "Important message".getBytes());
```

### Consume with Cancel Callback

```java
DeliverCallback deliverCallback = (consumerTag, delivery) -> {
    System.out.println("Message: " + delivery.getBodyAsString());
    System.out.println("Properties: " + delivery.getProperties());
};

CancelCallback cancelCallback = (consumerTag) -> {
    System.out.println("Consumer " + consumerTag + " was cancelled");
};

String tag = client.basicConsume(queueName, true, deliverCallback, cancelCallback);
```

### Manual Acknowledgment

```java
// autoAck = false for manual control
DeliverCallback callback = (consumerTag, delivery) -> {
    try {
        String message = delivery.getBodyAsString();
        // Process message
        processMessage(message);
        // Manually acknowledge
        client.basicAck(delivery);
    } catch (Exception e) {
        // Reject and requeue on error
        client.basicNack(delivery, true);
    }
};

client.basicConsume(queueName, false, callback);
```

## API Reference

### Constructor

```java
AwsomeMQClient(String connectionString, String queueName)
```

Creates a new AwsomeMQ client for Azure Service Bus.

### Methods

#### basicPublish

```java
void basicPublish(String routingKey, byte[] body)
void basicPublish(String routingKey, Map<String, Object> properties, byte[] body)
```

Publishes a message to the queue (RabbitMQ-style).

#### basicConsume

```java
String basicConsume(String queueName, boolean autoAck, DeliverCallback deliverCallback)
String basicConsume(String queueName, boolean autoAck, DeliverCallback deliverCallback, CancelCallback cancelCallback)
```

Starts consuming messages with a callback. Returns a consumer tag.

- `autoAck`: If true, messages are automatically acknowledged after successful processing
- `deliverCallback`: Called when a message is delivered
- `cancelCallback`: Called when the consumer is cancelled

#### basicCancel

```java
void basicCancel(String consumerTag)
```

Cancels a consumer.

#### basicAck

```java
void basicAck(Delivery delivery)
```

Manually acknowledges a message (use when autoAck=false).

#### basicNack

```java
void basicNack(Delivery delivery, boolean requeue)
```

Rejects a message and optionally requeues it.

### Delivery Object

The `Delivery` object wraps an Azure Service Bus message and provides:

```java
byte[] getBody()                    // Get raw message body
String getBodyAsString()            // Get message body as string
Map<String, Object> getProperties() // Get custom properties
String getMessageId()               // Get message ID
long getDeliveryCount()            // Get delivery attempt count
```

## Callbacks

### DeliverCallback

```java
@FunctionalInterface
public interface DeliverCallback {
    void handle(String consumerTag, Delivery delivery) throws Exception;
}
```

### CancelCallback

```java
@FunctionalInterface
public interface CancelCallback {
    void handle(String consumerTag) throws Exception;
}
```

## Running the Example

```bash
mvn clean compile exec:java -Dexec.mainClass="com.awsomeasb.MainExample"
```

## Architecture

AwsomeMQ provides a RabbitMQ-compatible API layer on top of Azure Service Bus:

```
┌─────────────────────┐
│   Your Application  │
│  (RabbitMQ-style)   │
└──────────┬──────────┘
           │
           ▼
┌─────────────────────┐
│   AwsomeMQClient    │
│  (Callback API)     │
└──────────┬──────────┘
           │
           ▼
┌─────────────────────┐
│ Azure Service Bus   │
│      (Backend)      │
└─────────────────────┘
```

## Why AwsomeMQ?

- **Familiar API**: If you know RabbitMQ, you know AwsomeMQ
- **Cloud Native**: Leverages Azure Service Bus for enterprise-grade messaging
- **Easy Migration**: Minimal code changes when moving from RabbitMQ to Azure
- **Async Processing**: Callback-based design for efficient message handling

## Dependencies

- Azure Service Bus SDK: 7.15.0
- SLF4J: 2.0.9

## License

MIT License
