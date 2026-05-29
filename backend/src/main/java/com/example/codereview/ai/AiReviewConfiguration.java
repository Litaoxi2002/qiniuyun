package com.example.codereview.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiReviewConfiguration {

    @Bean
    @ConditionalOnProperty(name = "app.ai.provider", havingValue = "mock", matchIfMissing = true)
    public AiReviewService mockAiReviewService() {
        return new MockAiReviewService();
    }
}
