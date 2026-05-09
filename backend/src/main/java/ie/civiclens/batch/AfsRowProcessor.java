package ie.civiclens.batch;

import ie.civiclens.model.AnnualFinancialStatement;
import ie.civiclens.repository.CategoryRepository;
import ie.civiclens.repository.CouncilRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.item.ItemProcessor;

import java.math.BigDecimal;

@Slf4j
@RequiredArgsConstructor
public class AfsRowProcessor implements ItemProcessor<AfsRow, AnnualFinancialStatement> {

    private final String councilSlug;
    private final CouncilRepository councilRepo;
    private final CategoryRepository categoryRepo;
    private final AfsCategoryMapper categoryMapper;

    @Override
    public AnnualFinancialStatement process(AfsRow row) {
        var council = councilRepo.findBySlug(councilSlug).orElse(null);
        if (council == null) {
            log.warn("Council not found for slug: {}", councilSlug);
            return null;
        }

        var slugOpt = categoryMapper.toSlug(row.getService());
        if (slugOpt.isEmpty()) {
            log.debug("No category mapping for AFS service: {}", row.getService());
            return null;
        }

        var category = categoryRepo.findBySlug(slugOpt.get()).orElse(null);
        if (category == null) {
            log.warn("Category not found for slug: {}", slugOpt.get());
            return null;
        }

        var stmt = new AnnualFinancialStatement();
        stmt.setCouncil(council);
        stmt.setCategory(category);
        stmt.setYear(Short.parseShort(row.getYear().trim()));
        stmt.setBudgetedAmount(parseAmount(row.getAdoptedEstimate()));
        stmt.setActualAmount(parseAmount(row.getActual()));
        return stmt;
    }

    private BigDecimal parseAmount(String raw) {
        if (raw == null || raw.isBlank()) return BigDecimal.ZERO;
        String cleaned = raw.trim().replaceAll("[€,\\s]", "");
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            log.warn("Could not parse amount: '{}'", raw);
            return BigDecimal.ZERO;
        }
    }
}
