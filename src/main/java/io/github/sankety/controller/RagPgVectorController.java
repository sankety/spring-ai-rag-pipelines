package io.github.sankety.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("pgvector")
@RequestMapping("/rag/pgvector")
public class RagPgVectorController {
    private static final Logger logger = LoggerFactory.getLogger(RagPgVectorController.class);

    private final ChatClient chatClient;
    private final VectorStore pgVectorStore;

    public RagPgVectorController(@Qualifier("pgVectorChatClient") ChatClient chatClient,
                                 @Qualifier("vectorStore") VectorStore pgVectorStore) {
        this.chatClient = chatClient;
        this.pgVectorStore = pgVectorStore;
    }

    @GetMapping
    public String ask(@RequestParam String prompt,
                      @RequestParam(defaultValue = "standard") String tier,
                      @RequestParam(required = false) String category) {
        logger.info("Requesting PGVector answer...");
        FilterExpressionBuilder filterBuilder = new FilterExpressionBuilder();
        Filter.Expression filter = StringUtils.hasText(category)
                ? filterBuilder.and(filterBuilder.eq("tier", tier), filterBuilder.eq("category", category)).build()
                : filterBuilder.eq("tier", tier).build();
        QuestionAnswerAdvisor ragAdvisor = QuestionAnswerAdvisor.builder(pgVectorStore)
                .searchRequest(SearchRequest.builder()
                        .topK(3)
                        .similarityThreshold(0.25)
                        .filterExpression(filter)
                        .build())
                .build();
        String response = chatClient.prompt()
                .advisors(ragAdvisor)
                .user(prompt)
                .call()
                .content();
        logger.info("PGVector request completed!");
        return response;
    }
}