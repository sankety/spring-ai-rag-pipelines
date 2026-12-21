package io.github.sankety.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RagConfigTest {

    @TempDir
    Path tempDir;

    private final RagConfig ragConfig = new RagConfig();

    @Test
    void vectorStoreEmbedsRulesAndCreatesCacheWhenCacheIsMissing() throws IOException {
        EmbeddingModel embeddingModel = embeddingModelWithSyntheticResponses();
        Path cacheFile = tempDir.resolve("rules.json");

        VectorStore vectorStore = ragConfig.simpleVectorStore(embeddingModel, cacheFile.toString());

        assertInstanceOf(SimpleVectorStore.class, vectorStore);
        assertTrue(Files.exists(cacheFile));
        String cacheContents = Files.readString(cacheFile);
        assertTrue(cacheContents.contains("Refunds above"));
        assertEquals(11, cacheContents.split("\"text\"").length - 1);
        verify(embeddingModel, atLeastOnce()).embed(any(Document.class));
    }

    @Test
    void vectorStoreLoadsExistingCacheWithoutCallingEmbeddingModel() {
        Path cacheFile = tempDir.resolve("existing-rules.json");
        ragConfig.simpleVectorStore(embeddingModelWithSyntheticResponses(), cacheFile.toString());
        EmbeddingModel embeddingModel = mock(EmbeddingModel.class);
        when(embeddingModel.dimensions()).thenReturn(2);

        VectorStore vectorStore = ragConfig.simpleVectorStore(embeddingModel, cacheFile.toString());

        assertInstanceOf(SimpleVectorStore.class, vectorStore);
        verify(embeddingModel, never()).embed(any(Document.class));
    }

    @Test
    void pgVectorDocumentsHaveTierSpecificLoyaltyRulesAndStructuredMetadata() {
        List<Document> documents = RagConfig.pgVectorDocuments();

        assertTrue(documents.stream().anyMatch(document ->
                "standard".equals(document.getMetadata().get("tier"))
                        && document.getText().contains("12 months")));
        assertTrue(documents.stream().anyMatch(document ->
                "platinum".equals(document.getMetadata().get("tier"))
                        && document.getText().contains("24 months")));
        assertTrue(documents.stream().allMatch(document ->
                document.getMetadata().containsKey("category")
                        && document.getMetadata().containsKey("tier")
                        && document.getMetadata().containsKey("region")));
        assertEquals(documents.size(), documents.stream().map(Document::getId).distinct().count());
    }

    @Test
    void chatClientSetsSystemPromptAndAddsQuestionAnswerAdvisor() {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        ChatClient chatClient = mock(ChatClient.class);
        VectorStore vectorStore = mock(VectorStore.class);
        when(builder.defaultSystem("Answer using the retrieved rules.")).thenReturn(builder);
        when(builder.defaultAdvisors(any(Advisor[].class))).thenReturn(builder);
        when(builder.build()).thenReturn(chatClient);

        ChatClient configuredClient = ragConfig.simpleVectorStoreChatClient(builder, vectorStore,
                "Answer using the retrieved rules.");

        assertSame(chatClient, configuredClient);
        verify(builder).defaultSystem("Answer using the retrieved rules.");
        assertQuestionAnswerAdvisorAdded(builder);
        verify(builder).build();
    }

    @Test
    void chatClientSkipsBlankSystemPromptButStillAddsAdvisor() {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        ChatClient chatClient = mock(ChatClient.class);
        VectorStore vectorStore = mock(VectorStore.class);
        when(builder.defaultAdvisors(any(Advisor[].class))).thenReturn(builder);
        when(builder.build()).thenReturn(chatClient);

        ChatClient configuredClient = ragConfig.simpleVectorStoreChatClient(builder, vectorStore, "   ");

        assertSame(chatClient, configuredClient);
        verify(builder, never()).defaultSystem(anyString());
        assertQuestionAnswerAdvisorAdded(builder);
        verify(builder).build();
    }

    private void assertQuestionAnswerAdvisorAdded(ChatClient.Builder builder) {
        var advisorCaptor = forClass(Advisor[].class);
        verify(builder).defaultAdvisors(advisorCaptor.capture());
        assertEquals(1, advisorCaptor.getValue().length);
        assertInstanceOf(QuestionAnswerAdvisor.class, advisorCaptor.getValue()[0]);
    }

    private EmbeddingModel embeddingModelWithSyntheticResponses() {
        EmbeddingModel embeddingModel = mock(EmbeddingModel.class);
        when(embeddingModel.dimensions()).thenReturn(2);
        when(embeddingModel.embed(any(Document.class))).thenReturn(new float[]{0.1f, 0.2f});
        return embeddingModel;
    }
}