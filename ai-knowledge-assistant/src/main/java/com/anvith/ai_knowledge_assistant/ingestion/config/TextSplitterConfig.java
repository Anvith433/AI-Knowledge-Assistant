package com.anvith.ai_knowledge_assistant.ingestion.config;

import com.anvith.ai_knowledge_assistant.ingestion.splitter.RecursiveTokenTextSplitter;
import org.springframework.ai.transformer.splitter.TextSplitter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TextSplitterConfig {

    @Bean
    public TextSplitter textSplitter(
            @Value("${app.rag.chunk-size:500}") int chunkSize,
            @Value("${app.rag.chunk-overlap:100}") int chunkOverlap
    ) {
        return new RecursiveTokenTextSplitter(chunkSize, chunkOverlap);
    }

}
