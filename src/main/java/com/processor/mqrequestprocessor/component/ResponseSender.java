package com.processor.mqrequestprocessor.component;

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