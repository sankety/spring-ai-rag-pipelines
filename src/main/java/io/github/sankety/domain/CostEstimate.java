package io.github.sankety.domain;

import java.math.BigDecimal;

public record CostEstimate(
        String sku,
        String name,
        int quantity,
        BigDecimal unitPriceInr,
        BigDecimal totalPriceInr) {
}
