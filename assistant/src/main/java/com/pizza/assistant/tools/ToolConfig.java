package com.pizza.assistant.tools;

import java.util.List;

import org.springframework.ai.tool.execution.DefaultToolExecutionExceptionProcessor;
import org.springframework.ai.tool.execution.ToolExecutionExceptionProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ToolConfig {

    /**
     * Normally, Spring AI tells the model about an error in a tool, and the model may try again. After too many calls
     * that would never end, so this one error stops the whole answer. Spring AI has a limit too, but only after 40 calls.
     */
    @Bean
    public ToolExecutionExceptionProcessor stopAfterTooManyCalls() {
        return DefaultToolExecutionExceptionProcessor.builder()
                .rethrowExceptions(List.of(ToolLog.TooManyCalls.class)).build();
    }
}
