package com.pizza.assistant;

import java.util.TimeZone;

import com.pizza.assistant.brand.Brands;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(Brands.class)
public class AssistantApplication {

    public static void main(String[] args) {
        // PostgreSQL doesn't accept the old name "Asia/Calcutta" that Windows gives to Java in India.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(AssistantApplication.class, args);
    }
}
