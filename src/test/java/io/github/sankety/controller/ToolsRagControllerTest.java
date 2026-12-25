package io.github.sankety.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ToolsRagController.class)
@ActiveProfiles("pgvector")
@TestPropertySource(properties = "spring.ai.vectorstore.type=simple")
class ToolsRagControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean(name = "pgToolsChatClient")
    private ChatClient chatClient;

    private ChatClient.ChatClientRequestSpec requestSpec;

    @BeforeEach
    void setUp() {
        requestSpec = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec responseSpec = mock(ChatClient.CallResponseSpec.class);
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(responseSpec);
        when(responseSpec.content()).thenReturn("Steel Pin: ₹10.00");
    }

    @Test
    void estimateReturnsToolChatResponse() throws Exception {
        mockMvc.perform(get("/rag/tools/estimate")
                        .param("prompt", "What is the price of Steel Pin"))
                .andExpect(status().isOk())
                .andExpect(content().string("Steel Pin: ₹10.00"));

        verify(requestSpec).user("What is the price of Steel Pin");
    }

    @Test
    void estimateRequiresPromptParameter() throws Exception {
        mockMvc.perform(get("/rag/tools/estimate"))
                .andExpect(status().isBadRequest());
    }
}
