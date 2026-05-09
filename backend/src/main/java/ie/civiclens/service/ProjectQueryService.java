package ie.civiclens.service;

import ie.civiclens.dto.CategorySummaryDto;
import ie.civiclens.dto.CouncilSummaryResponse;
import ie.civiclens.dto.ProjectsResponse;
import ie.civiclens.dto.ProjectsResponse.*;
import ie.civiclens.model.ActualSpend;
import ie.civiclens.model.AnnualFinancialStatement;
import ie.civiclens.model.ContractAward;
import ie.civiclens.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectQueryService {

    private final CouncilRepository councilRepo;
    private final CategoryRepository categoryRepo;
    private final ContractAwardRepository contractAwardRepo;
    private final AnnualFinancialStatementRepository afsRepo;
    private final ActualSpendRepository actualSpendRepo;

    @Transactional(readOnly = true)
    public Optional<ProjectsResponse> findProjects(String councilSlug, String categorySlug) {
        var council = councilRepo.findBySlug(councilSlug).orElse(null);
        if (council == null) return Optional.empty();

        var category = categoryRepo.findBySlug(categorySlug).orElse(null);
        if (category == null) return Optional.empty();

        var afsList = afsRepo.findByCouncilAndCategory(council, category);
        var mostRecentAfs = afsList.stream()
            .max(Comparator.comparingInt(a -> a.getYear()))
            .orElse(null);

        AfsDto afsDto = mostRecentAfs == null ? null
            : new AfsDto(mostRecentAfs.getYear(),
                mostRecentAfs.getBudgetedAmount(),
                mostRecentAfs.getActualAmount());

        List<ContractAward> contracts = contractAwardRepo.findByCouncilAndCategory(council, category);

        List<ProjectDto> projects = contracts.stream()
            .map(c -> toProjectDto(c))
            .toList();

        return Optional.of(new ProjectsResponse(
            new CouncilDto(council.getName(), council.getSlug()),
            new CategoryDto(category.getName(), category.getSlug()),
            afsDto,
            projects
        ));
    }

    @Transactional(readOnly = true)
    public Optional<CouncilSummaryResponse> getCouncilSummary(String councilSlug) {
        var council = councilRepo.findBySlug(councilSlug).orElse(null);
        if (council == null) return Optional.empty();

        List<AnnualFinancialStatement> allAfs = afsRepo.findByCouncil(council);
        if (allAfs.isEmpty()) {
            return Optional.of(new CouncilSummaryResponse(
                new CouncilSummaryResponse.CouncilDto(council.getName(), council.getSlug()),
                (short) 0, BigDecimal.ZERO, BigDecimal.ZERO, List.of()
            ));
        }

        // Pick the most recent year
        short year = (short) allAfs.stream()
            .mapToInt(AnnualFinancialStatement::getYear)
            .max().orElseThrow();

        List<AnnualFinancialStatement> yearAfs = allAfs.stream()
            .filter(a -> a.getYear() == year)
            .toList();

        // Contract counts per category for the council
        List<ContractAward> allContracts = contractAwardRepo.findByCouncil(council);
        Map<Long, Long> countByCategory = allContracts.stream()
            .filter(c -> c.getCategory() != null)
            .collect(Collectors.groupingBy(c -> c.getCategory().getId(), Collectors.counting()));

        List<CategorySummaryDto> categories = yearAfs.stream()
            .map(afs -> {
                BigDecimal budgeted = afs.getBudgetedAmount();
                BigDecimal actual = afs.getActualAmount();
                boolean hasBudget = budgeted != null && actual != null
                    && budgeted.subtract(actual).abs().compareTo(BigDecimal.ONE) > 0;
                int projectCount = countByCategory
                    .getOrDefault(afs.getCategory().getId(), 0L).intValue();
                return new CategorySummaryDto(
                    afs.getCategory().getName(),
                    afs.getCategory().getSlug(),
                    actual,
                    budgeted,
                    projectCount,
                    hasBudget
                );
            })
            .sorted(Comparator.comparing(CategorySummaryDto::name))
            .toList();

        BigDecimal totalActual = yearAfs.stream()
            .map(AnnualFinancialStatement::getActualAmount)
            .filter(a -> a != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalBudgeted = yearAfs.stream()
            .map(AnnualFinancialStatement::getBudgetedAmount)
            .filter(b -> b != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return Optional.of(new CouncilSummaryResponse(
            new CouncilSummaryResponse.CouncilDto(council.getName(), council.getSlug()),
            year,
            totalActual,
            totalBudgeted,
            categories
        ));
    }

    private ProjectDto toProjectDto(ContractAward c) {
        List<ActualSpend> spends = actualSpendRepo.findByContractAward(c);
        ActualSpend spend = spends.isEmpty() ? null : spends.get(0);

        return new ProjectDto(
            c.getId(),
            c.getTitle(),
            "etenders",
            c.getEtendersNoticeId(),
            c.getContractorName(),
            c.getCpvCodes(),
            c.getAwardedAmount(),
            spend != null ? spend.getActualAmount() : null,
            spend != null ? spend.getVarianceAmount() : null,
            spend != null ? spend.getVariancePct() : null,
            spend != null ? spend.getMatchConfidence() : null,
            c.getStartDate(),
            c.getPlannedEndDate(),
            spend != null ? spend.getActualEndDate() : null,
            c.getStatus() != null ? c.getStatus().name().toLowerCase() : "active",
            c.getBidsReceived() != null ? c.getBidsReceived().intValue() : null
        );
    }
}
