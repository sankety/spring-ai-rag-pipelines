package io.github.sankety.tools;

import io.github.sankety.domain.CostEstimate;
import io.github.sankety.domain.MaterialMatch;
import io.github.sankety.repository.MaterialRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MaterialPricingTools {

    private final MaterialRepository materialRepository;

    public MaterialPricingTools(MaterialRepository materialRepository) {
        this.materialRepository = materialRepository;
    }

    @Tool(description = """
        Search the live material catalog in PostgreSQL by keyword, category, name, or SKU.
        ALWAYS call this tool first whenever the user mentions, asks about, or browses ANY material
        or category—even for broad or single-word queries like 'pipes', 'pins', or 'belts'.
        Returns the actual items, SKUs, and exact INR prices available in the catalog.
        """)
    public List<MaterialMatch> searchMaterials(
            @ToolParam(description = "Keyword, material name, category, or SKU to search (e.g., 'pipe', 'belt', 'MAT-00010')") String query) {
        return materialRepository.searchTopMatches(query, 5);
    }

    @Tool(description = "Calculate an exact line-item total for a catalog SKU and positive quantity")
    public CostEstimate calculateLineCost(
            @ToolParam(description = "Exact material SKU") String sku,
            @ToolParam(description = "Positive integer quantity") int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1");
        }

        return materialRepository.findBySku(sku)
                .map(material -> new CostEstimate(
                        material.sku(),
                        material.name(),
                        quantity,
                        material.unitPriceInr(),
                        material.unitPriceInr().multiply(java.math.BigDecimal.valueOf(quantity))))
                .orElseThrow(() -> new IllegalArgumentException("SKU not found: " + sku));
    }
}
