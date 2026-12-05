package com.eazybytes.springai.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.stream.Collectors;
import static org.springframework.ai.chat.memory.ChatMemory.CONVERSATION_ID;

@RestController
@RequestMapping("/api/rag")
public class RAGController {
    @Value("classpath:/promptTemplates/systemPromptRandomDataTemplate.st")
    private Resource promptTemplate;
    @Value("classpath:/promptTemplates/hrSystemPromptTemplate.st")
    private Resource hrSystemTemplate;

    private final ChatClient chatClient;
    private final ChatClient chatClient2;
    private final ChatClient webSearchchatClient;
    private final VectorStore vectorStore;

    public RAGController(@Qualifier("chatMemoryChatClient") ChatClient chatClient,
                         @Qualifier("chatMemoryChatClient2") ChatClient chatClient2,
                         @Qualifier("webSearchRAGChatClient") ChatClient webSearchchatClient,
                         VectorStore vectorStore) {
        this.chatClient = chatClient;
        this.chatClient2 = chatClient2;
        this.vectorStore = vectorStore;
        this.webSearchchatClient = webSearchchatClient;
    }

    @GetMapping("/random/chat")
    public ResponseEntity<String> randomChat(@RequestHeader("username") String username,
                                             @RequestParam("message") String message) {
        SearchRequest searchRequest = SearchRequest.builder().query(message).topK(3).similarityThreshold(0.5).build();
        List<Document> similarDocs = vectorStore.similaritySearch(searchRequest);
        String similarContext = similarDocs.stream()
                .map(Document::getText)
                .collect(Collectors.joining(System.lineSeparator()));
        String answer = chatClient
                .prompt()
                .system(promptSystemSpec ->
                        promptSystemSpec.text(promptTemplate).param("documents", similarContext))
                .advisors(a -> a.param(CONVERSATION_ID, username))
                .user(message)
                .call().content();
        return ResponseEntity.ok(answer);
    }

    /*
    --- manual RAG approach ---
    Here, you are responsible for retrieving documents,
    preparing contextual information, and populating the prompt template

     User question
      ↓
     VectorStore.similaritySearch()
      ↓
     Retrieve relevant document chunks
      ↓
     Combine chunks into similarContext
      ↓
     Load hrSystemPromptTemplate.st
      ↓
     Replace {documents} with similarContext
      ↓
     Create system message
      ↓
     Send system message + user message to LLM
     */
    @GetMapping("/document/chat")
    public ResponseEntity<String> documentChat(@RequestHeader("username") String username,
                                               @RequestParam("message") String message) {
        SearchRequest searchRequest = SearchRequest.builder().query(message).topK(3).similarityThreshold(0.5).build();
        List<Document> similarDocs = vectorStore.similaritySearch(searchRequest);
        String similarContext = similarDocs.stream()
                .map(Document::getText)
                .collect(Collectors.joining(System.lineSeparator()));
        String answer = chatClient
                .prompt()
                .system(promptSystemSpec ->
                        promptSystemSpec.text(hrSystemTemplate).param("documents", similarContext))
                .advisors(a -> a.param(CONVERSATION_ID, username))
                .user(message)
                .call().content();
        return ResponseEntity.ok(answer);
    }

    /*
    --- advisor-based RAG approach ---
    Here, you are NOT responsible for retrieving documents,
    preparing contextual information, and populating the prompt template

    chatClient2.prompt()
      ↓
    user(message)
      ↓
    call()
      ↓
    RetrievalAugmentationAdvisor
      ↓
    VectorStoreDocumentRetriever
      ↓
    VectorStore similarity search
      ↓
    Retrieve relevant document chunks (up to 3)
      ↓
    ContextualQueryAugmenter
      ↓
    Populate default template provided by Spring:
        {context} = retrieved documents
        {query}   = user question
      ↓
    Replace original user message with augmented message
      ↓
    Send request to LLM

    Unlike the manual RAG approach hrSystemPromptTemplate.st is not used
     */
    @GetMapping("/document/chat2")
    public ResponseEntity<String> documentChat2(@RequestHeader("username") String username, @RequestParam("message") String message) {
        String answer = chatClient2
                .prompt()
                .advisors(a -> a.param(CONVERSATION_ID, username))
                .user(message)
                .call().content();
        return ResponseEntity.ok(answer);
    }

    @GetMapping("/web-search/chat")
    public ResponseEntity<String> webSearchChat(@RequestHeader("username") String username,
                                                @RequestParam("message") String message) {
        String answer = webSearchchatClient.prompt()
                .advisors(a -> a.param(CONVERSATION_ID, username))
                .user(message)
                .call().content();
        return ResponseEntity.ok(answer);
    }
}