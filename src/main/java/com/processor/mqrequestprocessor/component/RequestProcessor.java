package com.processor.mqrequestprocessor.component;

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