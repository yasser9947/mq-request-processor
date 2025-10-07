package com.processor.mqrequestprocessor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.jms.annotation.EnableJms;

@SpringBootApplication
@EnableJms
public class MqRequestProcessorApplication {

    public static void main(String[] args) {
        SpringApplication.run(MqRequestProcessorApplication.class, args);
    }

}
