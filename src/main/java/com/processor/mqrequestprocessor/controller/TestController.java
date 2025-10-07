package com.processor.mqrequestprocessor.controller;

import com.processor.mqrequestprocessor.service.MessageSender;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/test")
public class TestController {
    
    @Autowired
    private MessageSender messageSender;
    
    // Send test message to REQUEST.QUEUE
    @PostMapping("/send")
    public String sendTestMessage(@RequestBody String message) {
        messageSender.sendMessage("REQUEST.QUEUE", message);
        return "Message sent to REQUEST.QUEUE: " + message;
    }
    
    // Health check
    @GetMapping("/health")
    public String health() {
        return "Service is running";
    }
}