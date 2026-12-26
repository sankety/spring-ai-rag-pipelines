package io.github.sankety.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.StringUtils;
import io.github.sankety.tools.MaterialPricingTools;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Configuration
public class RagConfig {

    private static final List<String> CUSTOMER_TIERS = List.of("standard", "platinum");

    @Bean("simpleVectorStore")
    public VectorStore simpleVectorStore(
            EmbeddingModel embeddingModel,
            @Value("${rag.vector-store.cache-file:rules-vector-store.json}") String cacheFilePath) {
        SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();
        File cacheFile = new File(cacheFilePath);

        // Load cached vectors if already generated; otherwise embed the domain rules once
        if (cacheFile.exists()) {
            store.load(cacheFile);
        } else {
            store.add(simpleRuleDocuments());
            store.save(cacheFile);
        }
        return store;
    }

    @Bean("simpleVectorStoreChatClient")
    public ChatClient simpleVectorStoreChatClient(ChatClient.Builder builder,
                                                  @Qualifier("simpleVectorStore") VectorStore vectorStore,
                                                  @Value("${rag.system-prompt}") String systemPrompt) {
        QuestionAnswerAdvisor ragAdvisor = QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder()
                        .topK(3)                 // Inject only the top 3 matching rules
                        .similarityThreshold(0.5) // Ignore unrelated rules below 0.5 similarity
                        .build())
                .build();
        configureSystemPrompt(builder, systemPrompt);
        return builder
                .defaultAdvisors(ragAdvisor)
                .build();
    }

    @Bean("pgVectorChatClient")
    @Profile("pgvector")
    public ChatClient pgVectorChatClient(ChatClient.Builder builder,
                                         @Value("${rag.system-prompt}") String systemPrompt) {
        configureSystemPrompt(builder, systemPrompt);
        return builder.build();
    }

    @Bean("pgToolsChatClient")
    @Profile("pgvector")
    public ChatClient pgToolsChatClient(ChatClient.Builder builder,
                                        MaterialPricingTools materialPricingTools,
                                        @Value("${rag.tools-system-prompt}") String systemPrompt) {
        if (StringUtils.hasText(systemPrompt)) {
            builder.defaultSystem(systemPrompt);
        }
        builder.defaultTools(materialPricingTools);
        return builder.build();
    }

    @Bean
    @Profile("pgvector")
    public ApplicationRunner pgVectorSeeder(@Qualifier("vectorStore") VectorStore pgVectorStore,
                                            JdbcTemplate jdbcTemplate,
                                            @Value("${app.rag.pgvector-table}") String tableName) {
        return args -> {
            List<Document> seedDocuments = pgVectorDocuments();
            String safeTableName = validateTableName(tableName);
            List<String> ids = seedDocuments.stream().map(Document::getId).toList();
            String placeholders = String.join(", ", Collections.nCopies(ids.size(), "?"));
            String sql = "SELECT id::text FROM " + safeTableName + " WHERE id::text IN (" + placeholders + ")";
            Set<String> existingIds = new HashSet<>(jdbcTemplate.queryForList(sql, String.class, ids.toArray()));
            List<Document> missingDocuments = new ArrayList<>();
            for (Document document : seedDocuments) {
                if (!existingIds.contains(document.getId())) {
                    missingDocuments.add(document);
                }
            }
            if (!missingDocuments.isEmpty()) {
                pgVectorStore.add(missingDocuments);
            }
        };
    }

    static List<Document> pgVectorDocuments() {
        List<Document> documents = new ArrayList<>();
        for (Rule rule : domainRules()) {
            for (String tier : rule.tiers()) {
                documents.add(toDocument(rule, tier));
            }
        }
        return documents;
    }

    private static List<Document> simpleRuleDocuments() {
        List<Document> documents = new ArrayList<>();
        for (Rule rule : domainRules()) {
            String tier = rule.tiers().size() == CUSTOMER_TIERS.size() ? "all" : rule.tiers().getFirst();
            documents.add(toDocument(rule, tier));
        }
        return documents;
    }

    private static List<Rule> domainRules() {
        return List.of(
                new Rule("Refunds above ₹5,000 require manager approval.", "refunds", "all", CUSTOMER_TIERS),
                new Rule("Standard domestic shipping takes 3 to 5 business days.", "shipping", "domestic", CUSTOMER_TIERS),
                new Rule("Orders can only be cancelled within 2 hours of placement.", "orders", "all", CUSTOMER_TIERS),
                new Rule("Warranty claims require an uploaded invoice PDF.", "warranty", "all", CUSTOMER_TIERS),
                new Rule("Standard-tier loyalty points expire 12 months after the credit date.", "loyalty", "all", List.of("standard")),
                new Rule("Platinum-tier loyalty points expire 24 months after the credit date.", "loyalty", "all", List.of("platinum")),
                new Rule("Express delivery is unavailable for pin codes outside metro cities.", "delivery", "domestic", CUSTOMER_TIERS),
                new Rule("Promo codes cannot be combined with seasonal clearance discounts.", "promotions", "all", CUSTOMER_TIERS),
                new Rule("Damaged items must be reported within 48 hours of delivery.", "returns", "all", CUSTOMER_TIERS),
                new Rule("Gift cards are non-refundable and cannot be redeemed for cash.", "gift-cards", "all", CUSTOMER_TIERS),
                new Rule("Customer support escalations must be answered within 4 business hours.", "support", "all", CUSTOMER_TIERS)
        );
    }

    private static Document toDocument(Rule rule, String tier) {
        String identity = tier + "|" + rule.category() + "|" + rule.region() + "|" + rule.text();
        String id = UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8)).toString();
        return new Document(id, rule.text(), Map.of(
                "category", rule.category(),
                "tier", tier,
                "region", rule.region()));
    }

    private static String validateTableName(String tableName) {
        if (!StringUtils.hasText(tableName) || !tableName.matches("[a-z][a-z0-9_]*")) {
            throw new IllegalArgumentException("Invalid PGVector table name: " + tableName);
        }
        return tableName;
    }

    private static void configureSystemPrompt(ChatClient.Builder builder, String systemPrompt) {
        if (StringUtils.hasText(systemPrompt)) {
            builder.defaultSystem(systemPrompt);
        }
    }

    private record Rule(String text, String category, String region, List<String> tiers) {
    }
}