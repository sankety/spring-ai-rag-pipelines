package io.github.sankety.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RagPgVectorController.class)
@ActiveProfiles("pgvector")
@TestPropertySource(properties = "spring.ai.vectorstore.type=simple")
class RagPgVectorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean(name = "pgVectorChatClient")
    private ChatClient chatClient;

    @MockitoBean(name = "vectorStore")
    private VectorStore vectorStore;

    private ChatClient.ChatClientRequestSpec requestSpec;

    @BeforeEach
    void setUp() {
        requestSpec = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec responseSpec = mock(ChatClient.CallResponseSpec.class);
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.advisors(any(Advisor[].class))).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(responseSpec);
        when(responseSpec.content()).thenReturn("Mocked PGVector answer");
    }

    @Test
    void askUsesPgVectorAdvisorAndReturnsChatClientResponse() throws Exception {
        mockMvc.perform(get("/rag/pgvector")
                        .param("prompt", "loyalty points")
                        .param("tier", "platinum")
                        .param("category", "loyalty"))
                .andExpect(status().isOk())
                .andExpect(content().string("Mocked PGVector answer"));

        verify(requestSpec).user("loyalty points");
        var advisorCaptor = ArgumentCaptor.forClass(Advisor[].class);
        verify(requestSpec).advisors(advisorCaptor.capture());
        Assertions.assertInstanceOf(QuestionAnswerAdvisor.class, advisorCaptor.getValue()[0]);
    }

    @Test
    void askRequiresPromptParameter() throws Exception {
        mockMvc.perform(get("/rag/pgvector"))
                .andExpect(status().isBadRequest());
    }
}