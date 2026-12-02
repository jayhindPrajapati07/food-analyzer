package com.nutriscope.config;

import com.google.genai.Client;
import com.nutriscope.analysis.GeminiFoodAnalyzer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The AI analyser is created only when a Gemini API key is configured. */
@Configuration
@ConditionalOnExpression("!'${nutriscope.ai.api-key:}'.isBlank()")
public class AiConfig {

    @Bean(destroyMethod = "close")
    Client geminiClient(@Value("${nutriscope.ai.api-key}") String apiKey) {
        return Client.builder().apiKey(apiKey).build();
    }

    @Bean
    GeminiFoodAnalyzer geminiFoodAnalyzer(Client geminiClient, @Value("${nutriscope.ai.model}") String model) {
        return new GeminiFoodAnalyzer(geminiClient, model);
    }
}
