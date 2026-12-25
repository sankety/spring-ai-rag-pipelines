package io.github.sankety.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("pgvector")
@RequestMapping("/rag/tools")
public class ToolsRagController {

    private final ChatClient chatClient;

    public ToolsRagController(@Qualifier("pgToolsChatClient") ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    @GetMapping("/estimate")
    public String estimate(@RequestParam String prompt) {
        return chatClient.prompt()
                .user(prompt)
                .call()
                .content();
    }
}
