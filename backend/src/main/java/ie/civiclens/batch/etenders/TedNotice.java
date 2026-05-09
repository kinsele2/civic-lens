package ie.civiclens.batch.etenders;

import java.math.BigDecimal;
import java.util.List;

public record TedNotice(
    String publicationNumber,
    String title,
    String contractorName,
    BigDecimal totalValue,
    List<String> cpvCodes,
    String publicationDate,
    String startDate,
    String endDate
) {
    public boolean hasContractor() {
        return contractorName != null && !contractorName.isBlank();
    }
}
