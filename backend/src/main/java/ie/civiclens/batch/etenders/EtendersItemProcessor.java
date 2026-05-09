package ie.civiclens.batch.etenders;

import ie.civiclens.model.Category;
import ie.civiclens.model.ContractAward;
import ie.civiclens.model.Council;
import ie.civiclens.repository.CategoryRepository;
import ie.civiclens.repository.CouncilRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.item.ItemProcessor;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class EtendersItemProcessor implements ItemProcessor<TedNotice, ContractAward> {

    private final String councilSlug;
    private final CouncilRepository councilRepo;
    private final CategoryRepository categoryRepo;

    @Override
    public ContractAward process(TedNotice notice) {
        if (!notice.hasContractor()) {
            log.debug("Skipping notice {} — no contractor", notice.publicationNumber());
            return null;
        }

        Optional<Council> councilOpt = councilRepo.findBySlug(councilSlug);
        if (councilOpt.isEmpty()) {
            log.warn("Council not found: {}", councilSlug);
            return null;
        }

        ContractAward award = new ContractAward();
        award.setEtendersNoticeId(notice.publicationNumber());
        award.setTitle(notice.title());
        award.setContractorName(notice.contractorName());
        award.setAwardedAmount(notice.totalValue());
        award.setCouncil(councilOpt.get());
        award.setCpvCodes(notice.cpvCodes());
        award.setCategory(resolveCategory(notice.cpvCodes()));

        if (notice.publicationDate() != null) {
            award.setAwardDate(parseDate(notice.publicationDate()));
        }
        if (notice.startDate() != null) {
            award.setStartDate(parseDate(notice.startDate()));
        }
        if (notice.endDate() != null) {
            award.setPlannedEndDate(parseDate(notice.endDate()));
        }

        return award;
    }

    private Category resolveCategory(List<String> cpvCodes) {
        if (cpvCodes == null || cpvCodes.isEmpty()) return null;
        // Match on the first 4 digits of the main CPV code
        String prefix = cpvCodes.get(0).substring(0, Math.min(4, cpvCodes.get(0).length()));
        return categoryRepo.findByCpvPrefix(prefix).orElse(null);
    }

    private LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) return null;
        // TED dates may have timezone suffix e.g. "2025-03-25+01:00" — take first 10 chars
        return LocalDate.parse(raw.substring(0, 10));
    }
}
