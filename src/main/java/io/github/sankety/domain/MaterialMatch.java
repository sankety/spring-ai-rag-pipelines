package io.github.sankety.domain;

import java.math.BigDecimal;

public record MaterialMatch(
        String sku,
        String name,
        String category,
        String unit,
        BigDecimal unitPriceInr) {
}
