package com.ai.diagnostics.config;

import com.ai.diagnostics.service.DiagnosticsTools;
import com.ai.diagnostics.service.Assistant;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.service.AiServices;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiServicesConfig {

    @Bean
    public Assistant assistant(ChatLanguageModel chatLanguageModel, DiagnosticsTools diagnosticsTools) {
        return AiServices.builder(Assistant.class)
                .chatLanguageModel(chatLanguageModel)
                .tools(diagnosticsTools)
                .build();
    }
}
