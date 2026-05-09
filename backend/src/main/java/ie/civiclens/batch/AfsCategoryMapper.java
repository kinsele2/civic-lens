package ie.civiclens.batch;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AfsCategoryMapper {

    // Labels used in synthetic/CSV format (label-first)
    public static final List<String> KNOWN_LABELS = List.of(
        "Road Transport & Safety",
        "Housing & Building",
        "Water Services",
        "Development Management",
        "Environmental Services",
        "Recreation & Amenity",
        "Agriculture, Education, Health & Welfare",
        "Miscellaneous Services"
    );

    // All label forms observed in actual AFS PDFs (label-last format, Statement of Comprehensive Income)
    public static final List<String> ALL_PDF_LABELS = List.of(
        "Road Transport & Safety",
        "Roads, Transportation & Safety",
        "Roads Transportation & Safety",
        "Housing & Building",
        "Housing and Building",
        "Water Services",
        "Development Management",
        "Environmental Services",
        "Recreation & Amenity",
        "Agriculture, Education, Health & Welfare",
        "Agriculture. Education, Health & Welfare",
        "Agriculture, Education, Health and Welfare",
        "Miscellaneous Services"
    );

    // PDF label variants observed in actual Wicklow AFS 2023 (DHLGH standard format)
    private static final Map<String, String> LABEL_TO_SLUG = Map.ofEntries(
        Map.entry("road transport & safety",                    "roads"),
        Map.entry("roads, transportation & safety",             "roads"),
        Map.entry("roads transportation & safety",              "roads"),
        Map.entry("housing & building",                         "housing"),
        Map.entry("housing and building",                       "housing"),
        Map.entry("water services",                             "water"),
        Map.entry("development management",                     "planning"),
        Map.entry("environmental services",                     "environment"),
        Map.entry("recreation & amenity",                       "recreation"),
        Map.entry("agriculture, education, health & welfare",   "other"),
        Map.entry("agriculture. education, health & welfare",   "other"),
        Map.entry("agriculture, education, health and welfare", "other"),
        Map.entry("miscellaneous services",                     "misc")
    );

    public Optional<String> toSlug(String afsLabel) {
        if (afsLabel == null || afsLabel.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(LABEL_TO_SLUG.get(afsLabel.trim().toLowerCase()));
    }
}
