package io.github.sankety.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
@Profile("pgvector")
public class MaterialCatalogSeeder {

    @Bean("materialCatalogStartupRunner")
    ApplicationRunner materialCatalogSeeder(JdbcTemplate jdbcTemplate) {
        return args -> {
            Long count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM materials", Long.class);
            if (count != null && count > 0) {
                return;
            }

            jdbcTemplate.update("""
                    INSERT INTO materials (sku, name, category, unit, unit_price_inr)
                    VALUES
                        ('MAT-PIN-01', 'Steel Pin', 'Fasteners', 'piece', 10.00),
                        ('MAT-BELT-01', 'Rubber V-Belt', 'Belts', 'piece', 100.00),
                        ('MAT-BOLT-01', 'Hex Bolt M8', 'Fasteners', 'piece', 15.00)
                    ON CONFLICT (sku) DO UPDATE SET
                        name = EXCLUDED.name,
                        category = EXCLUDED.category,
                        unit = EXCLUDED.unit,
                        unit_price_inr = EXCLUDED.unit_price_inr
                    """);

            jdbcTemplate.update("""
                    INSERT INTO materials (sku, name, category, unit, unit_price_inr)
                    SELECT
                        'MAT-' || LPAD(n::text, 6, '0'),
                        CASE (n - 1) % 6
                            WHEN 0 THEN 'Synthetic Fastener ' || n
                            WHEN 1 THEN 'Synthetic Belt ' || n
                            WHEN 2 THEN 'Synthetic Bearing ' || n
                            WHEN 3 THEN 'Synthetic Valve ' || n
                            WHEN 4 THEN 'Synthetic Pipe ' || n
                            ELSE 'Synthetic Electrical ' || n
                        END,
                        CASE (n - 1) % 6
                            WHEN 0 THEN 'Fasteners'
                            WHEN 1 THEN 'Belts'
                            WHEN 2 THEN 'Bearings'
                            WHEN 3 THEN 'Valves'
                            WHEN 4 THEN 'Pipes'
                            ELSE 'Electrical'
                        END,
                        'piece',
                        (100 + ((n * 137) % 9000)) / 100.0
                    FROM generate_series(1, 100000) AS n
                    ON CONFLICT (sku) DO NOTHING
                    """);
        };
    }
}
