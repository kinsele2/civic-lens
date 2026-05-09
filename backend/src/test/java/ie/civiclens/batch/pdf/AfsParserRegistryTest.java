package ie.civiclens.batch.pdf;

import ie.civiclens.batch.AfsRow;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AfsParserRegistryTest {

    private final StandardAfsParser standardParser = new StandardAfsParser();
    private final AfsParserRegistry registry = new AfsParserRegistry(standardParser);

    @Test
    void returnsDefaultParserWhenNothingRegistered() {
        AfsParser resolved = registry.resolve("wicklow", 2023);
        assertThat(resolved).isSameAs(standardParser);
    }

    @Test
    void returnsRegisteredParserForMatchingCouncilAndYear() {
        AfsParser stubParser = new StubAfsParser();
        registry.register("clare", 2019, stubParser);

        AfsParser resolved = registry.resolve("clare", 2019);
        assertThat(resolved).isSameAs(stubParser);
    }

    @Test
    void returnsDefaultWhenYearDoesNotMatch() {
        AfsParser stubParser = new StubAfsParser();
        registry.register("clare", 2019, stubParser);

        assertThat(registry.resolve("clare", 2020)).isSameAs(standardParser);
    }

    @Test
    void returnsDefaultWhenCouncilDoesNotMatch() {
        AfsParser stubParser = new StubAfsParser();
        registry.register("clare", 2019, stubParser);

        assertThat(registry.resolve("galway", 2019)).isSameAs(standardParser);
    }

    @Test
    void laterRegistrationOverridesPrior() {
        AfsParser first = new StubAfsParser();
        AfsParser second = new StubAfsParser();
        registry.register("cork", 2021, first);
        registry.register("cork", 2021, second);

        assertThat(registry.resolve("cork", 2021)).isSameAs(second);
    }

    private static class StubAfsParser implements AfsParser {
        @Override
        public List<AfsRow> parse(PDDocument doc, int year) throws IOException {
            return List.of();
        }

        @Override
        public List<AfsRow> parseLines(List<String> lines, int year) {
            return List.of();
        }
    }
}
