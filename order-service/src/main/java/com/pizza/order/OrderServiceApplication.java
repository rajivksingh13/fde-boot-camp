package com.pizza.order;

import java.util.TimeZone;

import com.pizza.order.login.People;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(People.class)
public class OrderServiceApplication {

    public static void main(String[] args) {
        // The database driver sends this name to PostgreSQL. Windows laptops in India send the old
        // name "Asia/Calcutta", which the database image rejects. UTC works everywhere.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(OrderServiceApplication.class, args);
    }
}
