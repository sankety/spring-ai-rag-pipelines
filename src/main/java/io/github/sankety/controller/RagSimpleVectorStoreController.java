package io.github.sankety.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/rag/simple-vector-store")
public class RagSimpleVectorStoreController {
    private static final Logger logger = LoggerFactory.getLogger(RagSimpleVectorStoreController.class);

    private final ChatClient chatClient;

    public RagSimpleVectorStoreController(@Qualifier("simpleVectorStoreChatClient") ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    @GetMapping
    public String ask(@RequestParam String prompt) {
        logger.info("Requesting...");
        String response = chatClient.prompt()
                .user(prompt)
                .call()
                .content();
        logger.info("Request Completed!");

        return response;

    }

}
