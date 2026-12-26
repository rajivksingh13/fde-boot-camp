package com.pizza.assistant.model;

import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * The connection to Google. By default the library tries five times with growing pauses, so a customer would wait
 * for half a minute. We try twice, quickly. After that, the other model is the better plan, see SafeModels.
 */
@Configuration
@Profile("gemini")
public class GeminiConfig {

    @Bean
    Client googleClient(@Value("${spring.ai.google.genai.api-key}") String apiKey,
                        @Value("${assistant.models.call-timeout-ms}") int timeout) {
        return Client.builder()
                .apiKey(apiKey)
                .httpOptions(HttpOptions.builder()
                        .timeout(timeout)
                        .retryOptions(HttpRetryOptions.builder().attempts(2).initialDelay(0.3).build())
                        .build())
                .build();
    }
}
