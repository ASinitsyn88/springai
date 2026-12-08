package com.eazybytes.springai.config;

import com.eazybytes.springai.advisors.TokenUsageAuditAdvisor;
import com.eazybytes.springai.rag.PIIMaskingDocumentPostProcessor;
import org.springframework.ai.chat.cache.semantic.SemanticCacheAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.preretrieval.query.transformation.TranslationQueryTransformer;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatMemoryChatClientConfig {

    // By default, this bean is created by Spring automatically
    // You can create this bean if you want to define some custom chat memory parameters (Example: maxMessages)
    @Bean
    public ChatMemory chatMemory(JdbcChatMemoryRepository jdbcChatMemoryRepository) {
        return MessageWindowChatMemory.builder()
                .maxMessages(10)
                .chatMemoryRepository(jdbcChatMemoryRepository).build();
    }

    /*
    User Query
    │
    ▼
    Pre-Retrieval Processing
    └── Translate query into English
    │
    ▼
    Retrieval
    ├── Convert translated query into a vector embedding
    ├── Perform semantic similarity search
    └── Retrieve up to 3 relevant document chunks
    │
    ▼
    Post-Retrieval Processing
    └── Masking sensitive data
    │
    ▼
    │
    ▼
    Prompt Augmentation
    └── Enrich original prompt with retrieved context
    │
    ▼
    Response Generation
    └── LLM generates a context-aware response
     */
    @Bean
    public RetrievalAugmentationAdvisor retrievalAugmentationAdvisor(VectorStore vectorStore,
                                                                     ChatClient.Builder chatClientBuilder) {
        return RetrievalAugmentationAdvisor.builder()
                // Pre-retrieval prompt processing (translating prompt to English)
                .queryTransformers(TranslationQueryTransformer.builder()
                        .chatClientBuilder(chatClientBuilder.clone())
                        .targetLanguage("english").build())
                // Retrieval (fetch context information from vector database)
                .documentRetriever(VectorStoreDocumentRetriever.builder()
                        .vectorStore(vectorStore)
                        .topK(3)
                        .similarityThreshold(0.5).build())
                // Post-retrieval prompt processing (masking sensitive data)
                .documentPostProcessors(PIIMaskingDocumentPostProcessor.builder())
                .build();
    }

    @Bean("chatMemoryChatClient")
    public ChatClient chatClient(ChatClient.Builder chatClientBuilder, ChatMemory chatMemory) {
        Advisor loggerAdvisor = new SimpleLoggerAdvisor();
        Advisor tokenUsageAdvisor = new TokenUsageAuditAdvisor();
        // MessageChatMemoryAdvisor detects db automatically and stores chat messages in it. Otherwise, it uses in-memory impl
        Advisor memoryAdvisor = MessageChatMemoryAdvisor.builder(chatMemory).build();
        return chatClientBuilder
                .defaultAdvisors(loggerAdvisor, memoryAdvisor, tokenUsageAdvisor)
                .build();
    }

    @Bean("chatMemoryChatClient2")
    public ChatClient chatClient2(ChatClient.Builder chatClientBuilder,
                                  ChatMemory chatMemory,
                                  RetrievalAugmentationAdvisor  retrievalAugmentationAdvisor,
                                  SemanticCacheAdvisor semanticCacheAdvisor) {
        // Log input prompt / output
        Advisor loggerAdvisor = new SimpleLoggerAdvisor();
        // Log token consumption
        Advisor tokenUsageAdvisor = new TokenUsageAuditAdvisor();
        // MessageChatMemoryAdvisor detects db automatically and stores chat messages in it. Otherwise, it uses default in-memory impl
        Advisor memoryAdvisor = MessageChatMemoryAdvisor.builder(chatMemory).build();
        return chatClientBuilder
                .defaultAdvisors(
                        loggerAdvisor, // logs input prompt and output details
                        memoryAdvisor, // keeps chat history
                        tokenUsageAdvisor, // shows token consumption
                        retrievalAugmentationAdvisor, // Pre-retrieval | Vector store retrieval | Post-retrieval
                        semanticCacheAdvisor // cache questions and answers by meaning
                ).build();
    }
}