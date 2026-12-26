package io.github.sankety.repository;

import io.github.sankety.domain.MaterialMatch;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;

@Repository
public class MaterialRepository {

    private final JdbcClient jdbcClient;

    public MaterialRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcClient = JdbcClient.create(jdbcTemplate);
    }

    public List<MaterialMatch> searchTopMatches(String query, int limit) {
        if (!StringUtils.hasText(query)) {
            return List.of();
        }
        String trimmedQuery = query.trim();
        int safeLimit = Math.clamp(limit, 1, 20);

        Optional<MaterialMatch> exactSku = findBySku(trimmedQuery);
        return exactSku.map(List::of).orElseGet(() -> jdbcClient.sql("""
                        SELECT sku, name, category, unit, unit_price_inr
                        FROM materials
                        WHERE name ILIKE '%' || :query || '%'
                           OR similarity(name, :query) > 0.2
                        ORDER BY similarity(name, :query) DESC, name ASC
                        LIMIT :limit
                        """)
                .param("query", trimmedQuery)
                .param("limit", safeLimit)
                .query((rs, rowNum) -> new MaterialMatch(
                        rs.getString("sku"),
                        rs.getString("name"),
                        rs.getString("category"),
                        rs.getString("unit"),
                        rs.getBigDecimal("unit_price_inr")))
                .list());

    }

    public Optional<MaterialMatch> findBySku(String sku) {
        if (!StringUtils.hasText(sku)) {
            return Optional.empty();
        }
        return jdbcClient.sql("""
                        SELECT sku, name, category, unit, unit_price_inr
                        FROM materials
                        WHERE UPPER(sku) = UPPER(:sku)
                        """)
                .param("sku", sku.trim())
                .query((rs, rowNum) -> new MaterialMatch(
                        rs.getString("sku"),
                        rs.getString("name"),
                        rs.getString("category"),
                        rs.getString("unit"),
                        rs.getBigDecimal("unit_price_inr")))
                .optional();
    }
}
