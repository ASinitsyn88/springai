package com.eazybytes.springai.config;

import com.eazybytes.springai.advisors.TokenUsageAuditAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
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

    // 1. Advisor connects to a vector store that holds contextual information (for example, PDF for internal use)
    // 2. Reads the information, breaking it down into chunks
    @Bean
    public RetrievalAugmentationAdvisor retrievalAugmentationAdvisor(VectorStore vectorStore) {
        return RetrievalAugmentationAdvisor.builder().documentRetriever(VectorStoreDocumentRetriever.builder()
                .vectorStore(vectorStore)
                .topK(3)
                .similarityThreshold(0.5).build())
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
                                  RetrievalAugmentationAdvisor  retrievalAugmentationAdvisor) {
        // Log input prompt / output
        Advisor loggerAdvisor = new SimpleLoggerAdvisor();
        // Log token consumption
        Advisor tokenUsageAdvisor = new TokenUsageAuditAdvisor();
        // MessageChatMemoryAdvisor detects db automatically and stores chat messages in it. Otherwise, it uses default in-memory impl
        Advisor memoryAdvisor = MessageChatMemoryAdvisor.builder(chatMemory).build();
        return chatClientBuilder
                .defaultAdvisors(loggerAdvisor, memoryAdvisor, tokenUsageAdvisor, retrievalAugmentationAdvisor)
                .build();
    }
}