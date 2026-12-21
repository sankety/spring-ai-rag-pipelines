package io.github.sankety.config;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PgVectorSeederTest {

    @Test
    void seederAddsOnlyDocumentsMissingFromTheConfiguredTable() throws Exception {
        RagConfig config = new RagConfig();
        VectorStore vectorStore = mock(VectorStore.class);
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        List<Document> seedDocuments = RagConfig.pgVectorDocuments();
        String existingId = seedDocuments.getFirst().getId();
        when(jdbcTemplate.queryForList(anyString(), eq(String.class), any(Object[].class)))
                .thenReturn(List.of(existingId));

        ApplicationRunner seeder = config.pgVectorSeeder(vectorStore, jdbcTemplate, "rules_ollama_vectors");
        seeder.run(new DefaultApplicationArguments());

        @SuppressWarnings("unchecked")
        org.mockito.ArgumentCaptor<List<Document>> documentsToAdd =
                org.mockito.ArgumentCaptor.forClass((Class<List<Document>>) (Class<?>) List.class);
        verify(vectorStore).add(documentsToAdd.capture());
        assertEquals(seedDocuments.size() - 1, documentsToAdd.getValue().size());
        assertFalse(documentsToAdd.getValue().stream().anyMatch(document -> existingId.equals(document.getId())));
    }
}