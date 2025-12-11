# Using AwsomeMQ as a Library

This guide explains how to package and use AwsomeMQ in your own applications.

## 1. Build and Install to Local Maven Repository

```powershell
# Build and install to local Maven repository (~/.m2/repository)
mvn clean install
```

This creates:
- `awesomeasb-1.0.0.jar` - The library JAR
- `awesomeasb-1.0.0-sources.jar` - Source code JAR
- `awesomeasb-1.0.0-javadoc.jar` - Javadoc JAR

## 2. Use in Your Application

### Maven Project

Add to your `pom.xml`:

```xml
<dependencies>
    <dependency>
        <groupId>com.awsomeasb</groupId>
        <artifactId>awesomeasb</artifactId>
        <version>1.0.0</version>
    </dependency>
    
    <!-- Choose your SLF4J implementation -->
    <dependency>
        <groupId>org.slf4j</groupId>
        <artifactId>slf4j-simple</artifactId>
        <version>2.0.9</version>
    </dependency>
</dependencies>
```

### Gradle Project

Add to your `build.gradle`:

```gradle
dependencies {
    implementation 'com.awsomeasb:awesomeasb:1.0.0'
    implementation 'org.slf4j:slf4j-simple:2.0.9'
}
```

## 3. Example Usage in Your App

```java
import com.awsomeasb.AwsomeMQClient;
import com.awsomeasb.DeliverCallback;

public class MyApplication {
    public static void main(String[] args) {
        String connectionString = System.getenv("AZURE_SERVICEBUS_CONNECTION_STRING");
        String queueName = "myqueue";
        
        try (AwsomeMQClient client = new AwsomeMQClient(connectionString, queueName)) {
            
            // Publish a message
            client.basicPublish(queueName, "Hello World!".getBytes());
            
            // Consume messages
            DeliverCallback callback = (tag, delivery) -> {
                System.out.println("Received: " + delivery.getBodyAsString());
            };
            
            String consumerTag = client.basicConsume(queueName, true, callback);
            Thread.sleep(10000);
            client.basicCancel(consumerTag);
        }
    }
}
```

### Using Managed Identity

```java
import com.awsomeasb.AwsomeMQClient;

// Uses DefaultAzureCredential (Azure CLI, Managed Identity, etc.)
try (AwsomeMQClient client = new AwsomeMQClient(
        "myservicebus.servicebus.windows.net",
        "myqueue", 
        null)) {
    
    client.basicPublish("myqueue", "Secure message".getBytes());
}
```

## 4. Distribution Options

### Option A: Local Maven Repository (Development)
Already done with `mvn install` - available to all projects on your machine.

### Option B: Shared File System
Copy the JAR to a shared location and add as a dependency:

```xml
<dependency>
    <groupId>com.awsomeasb</groupId>
    <artifactId>awesomeasb</artifactId>
    <version>1.0.0</version>
    <scope>system</scope>
    <systemPath>C:/shared/libs/awesomeasb-1.0.0.jar</systemPath>
</dependency>
```

### Option C: Private Maven Repository (Recommended for Teams)

1. **Install to private repository** (e.g., Nexus, Artifactory, Azure Artifacts):

```powershell
# Configure your repository in ~/.m2/settings.xml first
mvn deploy
```

2. **Add repository to your application's pom.xml**:

```xml
<repositories>
    <repository>
        <id>my-private-repo</id>
        <url>https://my-company.com/maven</url>
    </repository>
</repositories>
```

### Option D: Build Uber JAR (with dependencies)

Add this to pom.xml and rebuild:

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-shade-plugin</artifactId>
    <version>3.5.1</version>
    <executions>
        <execution>
            <phase>package</phase>
            <goals>
                <goal>shade</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```

Then: `mvn clean package`

## 5. Quick Start for New Projects

```powershell
# Create new project
mkdir my-app
cd my-app

# Create pom.xml with dependency
cat > pom.xml @"
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0">
    <modelVersion>4.0.0</modelVersion>
    <groupId>com.mycompany</groupId>
    <artifactId>my-app</artifactId>
    <version>1.0.0</version>
    
    <dependencies>
        <dependency>
            <groupId>com.awsomeasb</groupId>
            <artifactId>awesomeasb</artifactId>
            <version>1.0.0</version>
        </dependency>
    </dependencies>
</project>
"@

# Create your app code
mkdir -p src/main/java/com/mycompany
# ... add your code ...

# Build and run
mvn clean package
```

## API Reference

### Main Classes

- **AwsomeMQClient** - Main client for publishing and consuming messages
- **DeliverCallback** - Callback interface for message delivery
- **CancelCallback** - Callback interface for consumer cancellation
- **Delivery** - Wrapper for received messages

### Core Methods

```java
// Publishing
void basicPublish(String routingKey, byte[] body)
void basicPublish(String routingKey, Map<String, Object> properties, byte[] body)

// Consuming
String basicConsume(String queueName, boolean autoAck, DeliverCallback callback)
String basicConsume(String queueName, boolean autoAck, DeliverCallback callback, CancelCallback cancelCallback)

// Consumer management
void basicCancel(String consumerTag)

// Message acknowledgment
void basicAck(Delivery delivery)
void basicNack(Delivery delivery, boolean requeue)
```

## Troubleshooting

**Issue: Dependency not found**
```
Solution: Run 'mvn install' in the awesomeasb project directory first
```

**Issue: SLF4J warnings**
```
Solution: Add an SLF4J implementation to your project (slf4j-simple, logback, log4j2, etc.)
```

**Issue: Authentication failures with Managed Identity**
```
Solution: 
- Run 'az login' for local development
- Grant Azure Service Bus Data Sender/Receiver roles
- Verify namespace URL format: 'namespace.servicebus.windows.net'
```

## Version History

- **1.0.0** - Initial release
  - RabbitMQ-style API
  - Connection string authentication
  - Managed Identity support
  - Callback-based message consumption
