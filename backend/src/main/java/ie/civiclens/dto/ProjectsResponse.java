package ie.civiclens.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ProjectsResponse(
    CouncilDto council,
    CategoryDto category,
    AfsDto afs,
    List<ProjectDto> projects
) {
    public record CouncilDto(String name, String slug) {}

    public record CategoryDto(String name, String slug) {}

    public record AfsDto(short year, BigDecimal budgeted, BigDecimal actual) {}

    public record ProjectDto(
        Long id,
        String title,
        String source,
        String etendersNoticeId,
        String contractor,
        List<String> cpvCodes,
        BigDecimal awardedAmount,
        BigDecimal actualAmount,
        BigDecimal varianceAmount,
        BigDecimal variancePct,
        BigDecimal matchConfidence,
        LocalDate startDate,
        LocalDate plannedEndDate,
        LocalDate actualEndDate,
        String status,
        Integer bidsReceived
    ) {}
}
