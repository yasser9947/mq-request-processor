# Migrating from IBM Service to Spring Boot with IBM MQ

## Overview

This guide explains how to replace an IBM service with a Spring Boot application while maintaining communication through IBM MQ.

**Important:** The IBM MQ configuration does NOT change. Only your application code changes.

---

## Architecture

### Before Migration
```
[Service A] --> IBM MQ (Queue: REQUEST.QUEUE) --> [IBM Service] 
                                                        |
                                                   Process Request
                                                        |
[Service A] <-- IBM MQ (Queue: RESPONSE.QUEUE) <-- [IBM Service]
```

### After Migration
```
[Service A] --> IBM MQ (Queue: REQUEST.QUEUE) --> [Spring Boot Service] 
                                                        |
                                                   Process Request
                                                        |
[Service A] <-- IBM MQ (Queue: RESPONSE.QUEUE) <-- [Spring Boot Service]
```

**Service A will not notice any difference. Same queues, same message format.**

---

## What Changes vs What Stays the Same

### Stays the Same (No Changes)
- IBM MQ Queue Manager
- Queue names (REQUEST.QUEUE, RESPONSE.QUEUE)
- Channel names
- Connection details (host, port)
- Message format
- Service A (no changes needed)

### Changes (Only Your Application)
- Replace IBM service with Spring Boot service
- Client connection code
- Business logic implementation in Spring

---

## Implementation Steps

### Step 1: Add Dependencies

Add IBM MQ Spring Boot Starter to your `pom.xml`:

```xml
<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter</artifactId>
    </dependency>
    
    <dependency>
        <groupId>com.ibm.mq</groupId>
        <artifactId>mq-jms-spring-boot-starter</artifactId>
        <version>3.2.4</version>
    </dependency>
</dependencies>
```

### Step 2: Configure IBM MQ Connection

Create `application.properties`:

```properties
# IBM MQ Configuration
ibm.mq.queue-manager=QM1
ibm.mq.channel=DEV.APP.SVRCONN
ibm.mq.conn-name=localhost(1414)
ibm.mq.user=admin
ibm.mq.password=passw0rd

# Optional: Use client mode
ibm.mq.user-authentication-mqcsp=true
```

**Note:** Use the SAME values that your IBM service currently uses.

### Step 3: Create Message Listener (Receive from Service A)

This listens to messages sent by Service A:

```java
package com.example.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

@Component
public class RequestProcessor {
    
    @Autowired
    private ResponseSender responseSender;
    
    // Listen to messages from Service A
    @JmsListener(destination = "REQUEST.QUEUE")
    public void processRequest(String request) {
        System.out.println("Received request from Service A: " + request);
        
        // Process the request (your business logic)
        String response = processBusinessLogic(request);
        
        // Send response back to Service A
        responseSender.sendResponse(response);
    }
    
    private String processBusinessLogic(String request) {
        // Your business logic here
        // Example: validate, transform, calculate, etc.
        return "Processed: " + request;
    }
}
```

### Step 4: Create Response Sender (Send back to Service A)

This sends responses back to Service A:

```java
package com.example.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Service;

@Service
public class ResponseSender {
    
    @Autowired
    private JmsTemplate jmsTemplate;
    
    public void sendResponse(String response) {
        jmsTemplate.convertAndSend("RESPONSE.QUEUE", response);
        System.out.println("Response sent to Service A: " + response);
    }
}
```

### Step 5: Enable JMS in Main Application

```java
package com.example;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.jms.annotation.EnableJms;

@SpringBootApplication
@EnableJms
public class Application {
    
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
```

---

## Message Flow Example

### Scenario: Service A sends order request

**Step 1:** Service A sends message to REQUEST.QUEUE
```json
{
  "orderId": "12345",
  "product": "Laptop",
  "quantity": 2
}
```

**Step 2:** Spring Boot service receives and processes
```java
@JmsListener(destination = "REQUEST.QUEUE")
public void processRequest(String request) {
    // Parse request
    Order order = parseOrder(request);
    
    // Validate
    if (isValid(order)) {
        // Process order
        String result = processOrder(order);
        
        // Send response
        responseSender.sendResponse(result);
    }
}
```

**Step 3:** Spring Boot sends response to RESPONSE.QUEUE
```json
{
  "orderId": "12345",
  "status": "SUCCESS",
  "message": "Order processed successfully"
}
```

**Step 4:** Service A receives response from RESPONSE.QUEUE

---

## Complete Working Example

```java
package com.example.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;

@Component
public class MessageHandler {
    
    @Autowired
    private JmsTemplate jmsTemplate;
    
    // Receive requests from Service A
    @JmsListener(destination = "REQUEST.QUEUE")
    public void handleRequest(String requestMessage) {
        try {
            System.out.println("Received: " + requestMessage);
            
            // Your business logic here
            String result = processRequest(requestMessage);
            
            // Send response back to Service A
            jmsTemplate.convertAndSend("RESPONSE.QUEUE", result);
            System.out.println("Response sent: " + result);
            
        } catch (Exception e) {
            // Handle errors
            String errorResponse = "ERROR: " + e.getMessage();
            jmsTemplate.convertAndSend("RESPONSE.QUEUE", errorResponse);
        }
    }
    
    private String processRequest(String request) {
        // Implement your business logic
        // Example: database operations, calculations, validations
        return "SUCCESS: Request processed";
    }
}
```

---

## Testing Strategy

### 1. Unit Testing
Test your business logic separately:
```java
@SpringBootTest
public class MessageHandlerTest {
    
    @Autowired
    private MessageHandler handler;
    
    @Test
    public void testProcessRequest() {
        String request = "test request";
        // Test your logic
    }
}
```

### 2. Integration Testing with IBM MQ
Run both services in parallel:
- Keep IBM service running
- Start Spring Boot service on different port/instance
- Service A sends request
- Both services receive (for testing)
- Compare responses
- Gradually switch Service A to point to Spring service

### 3. Monitor Queues
```bash
# Check REQUEST.QUEUE depth
echo "DISPLAY QLOCAL(REQUEST.QUEUE) CURDEPTH" | runmqsc QM1

# Check RESPONSE.QUEUE depth
echo "DISPLAY QLOCAL(RESPONSE.QUEUE) CURDEPTH" | runmqsc QM1

# See active connections
echo "DISPLAY CONN(*) ALL" | runmqsc QM1
```

---

## Handling Different Message Formats

### JSON Messages
```java
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class JsonMessageHandler {
    
    private ObjectMapper objectMapper = new ObjectMapper();
    
    @JmsListener(destination = "REQUEST.QUEUE")
    public void handleJsonRequest(String jsonMessage) {
        try {
            // Parse JSON
            RequestDto request = objectMapper.readValue(
                jsonMessage, 
                RequestDto.class
            );
            
            // Process
            ResponseDto response = processRequest(request);
            
            // Send back as JSON
            String responseJson = objectMapper.writeValueAsString(response);
            jmsTemplate.convertAndSend("RESPONSE.QUEUE", responseJson);
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
```

### XML Messages
```java
import javax.xml.bind.JAXBContext;

@Component
public class XmlMessageHandler {
    
    @JmsListener(destination = "REQUEST.QUEUE")
    public void handleXmlRequest(String xmlMessage) {
        // Parse and process XML
        // Use JAXB or similar library
    }
}
```

---

## Error Handling

### Strategy 1: Error Queue
Send failed messages to error queue:
```java
@JmsListener(destination = "REQUEST.QUEUE")
public void handleRequest(String message) {
    try {
        processRequest(message);
    } catch (Exception e) {
        // Send to error queue for investigation
        jmsTemplate.convertAndSend("ERROR.QUEUE", 
            "Failed: " + message + " | Error: " + e.getMessage());
    }
}
```

### Strategy 2: Retry Mechanism
```java
@JmsListener(destination = "REQUEST.QUEUE")
public void handleRequest(String message) {
    int maxRetries = 3;
    int attempt = 0;
    
    while (attempt < maxRetries) {
        try {
            processRequest(message);
            return; // Success
        } catch (Exception e) {
            attempt++;
            if (attempt >= maxRetries) {
                // Send error response after all retries
                jmsTemplate.convertAndSend("RESPONSE.QUEUE", 
                    "ERROR: Maximum retries exceeded");
            }
        }
    }
}
```

---

## Troubleshooting

### Issue: Messages not being consumed
**Solution:**
- Check that Spring Boot application is running
- Verify @EnableJms is present
- Check queue names are correct
- Verify connection to IBM MQ is successful

### Issue: MQRC 2035 (Not Authorized)
**Solution:**
- Verify username/password
- Check channel authentication settings
- Ensure user has proper permissions on queues

### Issue: Messages consumed but no response
**Solution:**
- Check response queue name
- Verify JmsTemplate is configured correctly
- Check logs for exceptions
- Ensure Service A is listening on correct response queue

### Issue: Connection timeout
**Solution:**
- Verify IBM MQ is running
- Check firewall rules
- Confirm host and port are correct
- Test connection using IBM MQ client tools first

---

## Security Best Practices

### 1. Use Environment Variables
```properties
ibm.mq.user=${MQ_USER}
ibm.mq.password=${MQ_PASSWORD}
ibm.mq.queue-manager=${MQ_QUEUE_MANAGER}
ibm.mq.conn-name=${MQ_HOST}:${MQ_PORT}
```

### 2. Enable SSL/TLS
```properties
ibm.mq.ssl-cipher-suite=TLS_RSA_WITH_AES_128_CBC_SHA256
ibm.mq.ssl-peer-name=CN=QMGR
```

### 3. Use Service Accounts
Create dedicated service account with minimal permissions:
- READ permission on REQUEST.QUEUE
- WRITE permission on RESPONSE.QUEUE
- CONNECT permission on Queue Manager

---

## Deployment Checklist

- [ ] Dependencies added to pom.xml
- [ ] Configuration properties set correctly
- [ ] Message listener implemented
- [ ] Response sender implemented
- [ ] Error handling added
- [ ] Unit tests written
- [ ] Integration tests passed
- [ ] IBM MQ connection verified
- [ ] Security credentials configured
- [ ] Logging configured
- [ ] Monitoring/alerting set up
- [ ] Documentation updated

---

## Quick Docker Setup for Testing

```bash
# Run IBM MQ in Docker
docker run -d \
  -e LICENSE=accept \
  -e MQ_QMGR_NAME=QM1 \
  -p 1414:1414 \
  -p 9443:9443 \
  --name ibmmq \
  icr.io/ibm-messaging/mq:latest

# Create queues for testing
docker exec -it ibmmq bash
runmqsc QM1

# Inside runmqsc, run:
DEFINE QLOCAL(REQUEST.QUEUE)
DEFINE QLOCAL(RESPONSE.QUEUE)
DEFINE QLOCAL(ERROR.QUEUE)
end
```

Access web console: https://localhost:9443/ibmmq/console/  
Default credentials: admin/passw0rd

---

## Summary

**Key Points:**
- Service A continues to work without any changes
- Spring Boot service replaces IBM service transparently
- IBM MQ configuration stays the same
- Use same queue names as before
- Message format must remain compatible

**Migration is simple because:**
- IBM MQ handles all the complexity
- Queue names stay the same
- Message contract between Service A and your service is unchanged
- You can run both services in parallel during transition

The Spring Boot service acts as a drop-in replacement for the IBM service from Service A's perspective.