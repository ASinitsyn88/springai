package com.eazybytes.springai.config;

import io.qdrant.client.QdrantClient;
import org.springframework.ai.chat.cache.semantic.SemanticCache;
import org.springframework.ai.chat.cache.semantic.SemanticCacheAdvisor;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.qdrant.QdrantVectorStore;
import org.springframework.ai.vectorstore.redis.cache.semantic.DefaultSemanticCache;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import redis.clients.jedis.RedisClient;

@Configuration
public class SemanticCacheConfig {

    // Initially we used Redis to store cache (prompts + answers)
//    @Bean
//    public RedisClient redisClient(@Value("${spring.data.redis.host:localhost}") String host,
//                                   @Value("${spring.data.redis.port:6379}") int port) {
//        return RedisClient.builder().hostAndPort(host, port).build();
//    }

    // Semantic cache using RedisClient
//    @Bean
//    public SemanticCache semanticCache(RedisClient redisClient, EmbeddingModel embeddingModel) {
//        return DefaultSemanticCache.builder()
//                .jedisClient(redisClient)
//                .embeddingModel(embeddingModel)
//                .similarityThreshold(0.9)
//                .indexName("eazybytes-semantic-cache")
//                .prefix("cache:")
//                .build();
//    }

    // Vector database will be used to store cache (prompts + answers)
    @Bean("cacheVectorStore")
    public VectorStore cacheVectorStore(QdrantClient qdrantClient, EmbeddingModel embeddingModel) {
        return QdrantVectorStore.builder(qdrantClient, embeddingModel)
                .collectionName("semantic-cache")
                .initializeSchema(true)
                .build();
    }

    // Semantic cache using vector store
    @Bean
    public SemanticCache semanticCache(@Qualifier("cacheVectorStore") VectorStore vectorStore,
                                       EmbeddingModel embeddingModel) {
        return DefaultSemanticCache.builder()
                .vectorStore(vectorStore)
                .embeddingModel(embeddingModel)
                .similarityThreshold(0.8)
                .build();
    }

    @Bean
    public SemanticCacheAdvisor semanticCacheAdvisor(SemanticCache semanticCache) {
        return SemanticCacheAdvisor.builder().cache(semanticCache).build();
    }
}