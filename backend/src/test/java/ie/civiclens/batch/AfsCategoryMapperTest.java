package ie.civiclens.batch;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class AfsCategoryMapperTest {

    private final AfsCategoryMapper mapper = new AfsCategoryMapper();

    @ParameterizedTest(name = "\"{0}\" -> \"{1}\"")
    @CsvSource({
        "Road Transport & Safety,              roads",
        "Housing & Building,                   housing",
        "Water Services,                       water",
        "Development Management,               planning",
        "Environmental Services,               environment",
        "Recreation & Amenity,                 recreation",
        "'Agriculture, Education, Health & Welfare', other",
        "Miscellaneous Services,               misc"
    })
    void mapsKnownAfsLabelsToSlug(String afsLabel, String expectedSlug) {
        assertThat(mapper.toSlug(afsLabel)).contains(expectedSlug);
    }

    @Test
    void matchingIsCaseInsensitive() {
        assertThat(mapper.toSlug("road transport & safety")).contains("roads");
        assertThat(mapper.toSlug("ROAD TRANSPORT & SAFETY")).contains("roads");
    }

    @Test
    void matchingIgnoresLeadingAndTrailingWhitespace() {
        assertThat(mapper.toSlug("  Road Transport & Safety  ")).contains("roads");
    }

    @Test
    void returnsEmptyForCompletelyUnknownLabel() {
        assertThat(mapper.toSlug("Something Completely Unknown")).isEmpty();
    }

    @Test
    void returnsEmptyForNullInput() {
        assertThat(mapper.toSlug(null)).isEmpty();
    }

    @Test
    void returnsEmptyForBlankInput() {
        assertThat(mapper.toSlug("   ")).isEmpty();
    }
}
