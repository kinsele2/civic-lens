package ie.civiclens.dto;

import java.math.BigDecimal;

public record CategorySummaryDto(
    String name,
    String slug,
    BigDecimal actual,
    BigDecimal budgeted,
    int projectCount,
    boolean hasBudget
) {}
