package io.github.sankety.tools;

import io.github.sankety.domain.CostEstimate;
import io.github.sankety.domain.MaterialMatch;
import io.github.sankety.repository.MaterialRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MaterialPricingToolsTest {

    @Test
    void searchMaterialsReturnsCatalogMatches() {
        MaterialRepository repository = mock(MaterialRepository.class);
        MaterialMatch match = new MaterialMatch(
                "MAT-PIN-01", "Steel Pin", "Fasteners", "piece", new BigDecimal("10.00"));
        when(repository.searchTopMatches("steel pin", 5)).thenReturn(List.of(match));

        List<MaterialMatch> result = new MaterialPricingTools(repository).searchMaterials("steel pin");

        assertEquals(List.of(match), result);
        verify(repository).searchTopMatches("steel pin", 5);
    }

    @Test
    void calculateLineCostUsesBigDecimalMultiplication() {
        MaterialRepository repository = mock(MaterialRepository.class);
        MaterialMatch match = new MaterialMatch(
                "MAT-PIN-01", "Steel Pin", "Fasteners", "piece", new BigDecimal("10.00"));
        when(repository.findBySku("MAT-PIN-01")).thenReturn(Optional.of(match));

        CostEstimate result = new MaterialPricingTools(repository).calculateLineCost("MAT-PIN-01", 50);

        assertEquals(new BigDecimal("500.00"), result.totalPriceInr());
        assertEquals(50, result.quantity());
    }

    @Test
    void calculateLineCostRejectsNonPositiveQuantity() {
        MaterialPricingTools tools = new MaterialPricingTools(mock(MaterialRepository.class));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> tools.calculateLineCost("MAT-PIN-01", 0));

        assertTrue(exception.getMessage().contains("at least 1"));
    }

    @Test
    void calculateLineCostRejectsUnknownSku() {
        MaterialRepository repository = mock(MaterialRepository.class);
        when(repository.findBySku("MAT-MISSING")).thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new MaterialPricingTools(repository).calculateLineCost("MAT-MISSING", 1));

        assertTrue(exception.getMessage().contains("MAT-MISSING"));
    }
}
