package ie.civiclens.batch.etenders;

import ie.civiclens.model.Category;
import ie.civiclens.model.ContractAward;
import ie.civiclens.repository.CategoryRepository;
import ie.civiclens.repository.CouncilRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.item.ItemProcessor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class OgpCsvProcessor implements ItemProcessor<OgpCsvRow, ContractAward> {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // Keyword → category slug, checked in order (most specific first)
    private static final Map<String, List<String>> KEYWORD_SLUGS = Map.ofEntries(
        Map.entry("housing",    List.of("housing", "dwelling", "residential", "social house", "social housing", "retrofit housing")),
        Map.entry("water",      List.of("flood relief", "wastewater", "sewage", "water supply", "storm drain", "drainage", "reservoir", "pumping station")),
        Map.entry("roads",      List.of("road", "bridge", "pedestrian", "cyclist", "cycle track", "footpath", "carriageway", "roundabout", "chip spreader", "road roller", "tyre roller", "asphalt", "surfacing", "pavement", "traffic")),
        Map.entry("environment",List.of("environment", "waste management", "recycling", "landfill", "litter", "biodiversity")),
        Map.entry("recreation", List.of("recreation", "leisure", "playground", "sport", "amenity", "park", "pitch")),
        Map.entry("planning",   List.of("planning", "survey", "mapping", "geodata", "archaeological", "gis"))
    );

    private final String councilName;
    private final String councilSlug;
    private final CouncilRepository councilRepo;
    private final CategoryRepository categoryRepo;

    @Override
    public ContractAward process(OgpCsvRow row) {
        if (!councilName.equals(row.getContractingAuthority())) {
            return null;
        }

        if (isNullOrBlank(row.getAwardPublished())) {
            log.debug("Skipping row {} — blank award published date", row.getTenderId());
            return null;
        }

        if (isNullOrBlank(row.getAwardedValue())) {
            log.debug("Skipping row {} — blank awarded value", row.getTenderId());
            return null;
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(row.getAwardedValue());
        } catch (NumberFormatException e) {
            log.debug("Skipping row {} — unparseable awarded value: {}", row.getTenderId(), row.getAwardedValue());
            return null;
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            log.debug("Skipping row {} — non-positive awarded value: {}", row.getTenderId(), amount);
            return null;
        }

        var councilOpt = councilRepo.findBySlug(councilSlug);
        if (councilOpt.isEmpty()) {
            log.warn("Council not found for slug: {}", councilSlug);
            return null;
        }

        var award = new ContractAward();
        award.setEtendersNoticeId("OGP-" + row.getTenderId());
        award.setTitle(row.getContractName());
        award.setAwardedAmount(amount);
        award.setCouncil(councilOpt.get());
        award.setAwardDate(parseDate(row.getAwardPublished()));

        String supplier = row.getAwardedSuppliers();
        award.setContractorName(isNullOrBlank(supplier) ? null : supplier);

        if (!isNullOrBlank(row.getMainCpvCode())) {
            award.setCpvCodes(List.of(row.getMainCpvCode()));
            String prefix = row.getMainCpvCode().substring(0, Math.min(4, row.getMainCpvCode().length()));
            award.setCategory(categoryRepo.findByCpvPrefix(prefix).orElse(null));
        }

        // Keyword fallback when CPV lookup gives no category
        if (award.getCategory() == null) {
            award.setCategory(inferCategoryFromTitle(row.getContractName()));
        }

        return award;
    }

    private Category inferCategoryFromTitle(String title) {
        if (title == null) return null;
        String lower = title.toLowerCase();
        for (var entry : KEYWORD_SLUGS.entrySet()) {
            String slug = entry.getKey();
            for (String keyword : entry.getValue()) {
                if (lower.contains(keyword)) {
                    Optional<Category> cat = categoryRepo.findBySlug(slug);
                    if (cat.isPresent()) return cat.get();
                }
            }
        }
        return null;
    }

    private static boolean isNullOrBlank(String s) {
        return s == null || s.isBlank() || "NULL".equals(s);
    }

    private static LocalDate parseDate(String raw) {
        if (isNullOrBlank(raw)) return null;
        return LocalDate.parse(raw, DATE_FMT);
    }
}
