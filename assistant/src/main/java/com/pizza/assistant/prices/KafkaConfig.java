package com.pizza.assistant.prices;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
@Profile("prices-kafka")
public class KafkaConfig {

    /** The database is away? Try again every second until it works. The default gives up, and the price would be lost. */
    @Bean
    DefaultErrorHandler tryAgain() {
        return new DefaultErrorHandler(new FixedBackOff(1000, FixedBackOff.UNLIMITED_ATTEMPTS));
    }
}
