package ie.civiclens.dto;

import java.math.BigDecimal;
import java.util.List;

public record CouncilSummaryResponse(
    CouncilDto council,
    short year,
    BigDecimal totalActual,
    BigDecimal totalBudgeted,
    List<CategorySummaryDto> categories
) {
    public record CouncilDto(String name, String slug) {}
}
