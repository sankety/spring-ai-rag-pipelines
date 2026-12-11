package io.github.sankety.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.io.File;
import java.util.List;

@Configuration
public class RagConfig {

    @Bean
    public VectorStore vectorStore(
            EmbeddingModel embeddingModel,
            @Value("${rag.vector-store.cache-file:rules-vector-store.json}") String cacheFilePath) {
        SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();
        File cacheFile = new File(cacheFilePath);

        // Load cached vectors if already generated; otherwise embed the 10 rules once
        if (cacheFile.exists()) {
            store.load(cacheFile);
        } else {
            // Dummy rules
            List<Document> rules = List.of(
                    new Document("Rule 1: Refunds above ₹5,000 require manager approval."),
                    new Document("Rule 2: Standard domestic shipping takes 3 to 5 business days."),
                    new Document("Rule 3: Orders can only be cancelled within 2 hours of placement."),
                    new Document("Rule 4: Warranty claims require an uploaded invoice PDF."),
                    new Document("Rule 5: Loyalty points expire 12 months after the credit date."),
                    new Document("Rule 6: Express delivery is unavailable for pin codes outside metro cities."),
                    new Document("Rule 7: Promo codes cannot be combined with seasonal clearance discounts."),
                    new Document("Rule 8: Damaged items must be reported within 48 hours of delivery."),
                    new Document("Rule 9: Gift cards are non-refundable and cannot be redeemed for cash."),
                    new Document("Rule 10: Customer support escalations must be answered within 4 business hours.")
            );
            store.add(rules);
            store.save(cacheFile);
        }
        return store;
    }

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder, VectorStore vectorStore, @Value("${rag.system-prompt}") String systemPrompt) {
        QuestionAnswerAdvisor ragAdvisor = QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder()
                        .topK(3)                 // Inject only the top 3 matching rules
                        .similarityThreshold(0.5) // Ignore unrelated rules below 0.5 similarity
                        .build())
                .build();
        if (StringUtils.hasText(systemPrompt)) {
            builder.defaultSystem(systemPrompt);
        }
        return builder
                .defaultAdvisors(ragAdvisor)
                .build();
    }
}