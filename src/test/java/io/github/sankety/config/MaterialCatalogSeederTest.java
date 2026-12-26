package io.github.sankety.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MaterialCatalogSeederTest {

    @Test
    void seederDoesNothingWhenCatalogAlreadyHasRows() throws Exception {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM materials", Long.class)).thenReturn(100000L);

        ApplicationRunner runner = new MaterialCatalogSeeder()
                .materialCatalogSeeder(jdbcTemplate);
        runner.run(new DefaultApplicationArguments());

        verify(jdbcTemplate, never()).update(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void seederInsertsAnchorsAndSyntheticCatalogWhenEmpty() throws Exception {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM materials", Long.class)).thenReturn(0L);

        ApplicationRunner runner = new MaterialCatalogSeeder()
                .materialCatalogSeeder(jdbcTemplate);
        runner.run(new DefaultApplicationArguments());

        verify(jdbcTemplate, org.mockito.Mockito.times(2))
                .update(org.mockito.ArgumentMatchers.anyString());
    }
}
