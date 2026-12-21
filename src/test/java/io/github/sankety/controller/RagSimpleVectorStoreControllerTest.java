package io.github.sankety.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;

@WebMvcTest(RagSimpleVectorStoreController.class)
class RagSimpleVectorStoreControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean(name = "simpleVectorStoreChatClient")
    private ChatClient chatClient;

    private ChatClient.ChatClientRequestSpec requestSpec;

    @BeforeEach
    void setUp() {
        requestSpec = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec responseSpec = mock(ChatClient.CallResponseSpec.class);
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(responseSpec);
        when(responseSpec.content()).thenReturn("Mocked answer");
    }

    @Test
    void askReturnsChatClientResponse() throws Exception {
        mockMvc.perform(get("/rag/simple-vector-store").param("prompt", "shipping times"))
                .andExpect(status().isOk())
                .andExpect(content().string("Mocked answer"));

        verify(requestSpec).user("shipping times");
    }

    @Test
    void askRequiresPromptParameter() throws Exception {
        mockMvc.perform(get("/rag/simple-vector-store"))
                .andExpect(status().isBadRequest());
    }
}