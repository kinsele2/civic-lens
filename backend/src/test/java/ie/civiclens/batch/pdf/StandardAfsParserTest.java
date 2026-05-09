package ie.civiclens.batch.pdf;

import ie.civiclens.batch.AfsRow;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StandardAfsParserTest {

    private final StandardAfsParser parser = new StandardAfsParser();

    // --- Happy path ---

    @Test
    void parsesAllEightStandardServiceRows() {
        List<String> lines = List.of(
            "Statement of Comprehensive Income",
            "Road Transport & Safety    12,500,000   12,800,000   13,100,000",
            "Housing & Building         45,000,000   44,200,000   43,800,000",
            "Water Services              8,200,000    8,100,000    8,050,000",
            "Development Management      3,100,000    3,000,000    2,950,000",
            "Environmental Services      9,500,000    9,600,000    9,700,000",
            "Recreation & Amenity        4,200,000    4,100,000    4,050,000",
            "Agriculture, Education, Health & Welfare  1,800,000  1,750,000  1,720,000",
            "Miscellaneous Services      2,100,000    2,050,000    2,000,000"
        );

        List<AfsRow> rows = parser.parseLines(lines, 2023);

        assertThat(rows).hasSize(8);
    }

    @Test
    void parsesRoadsRowCorrectly() {
        List<String> lines = List.of(
            "Road Transport & Safety    12,500,000   12,800,000   13,100,000"
        );

        List<AfsRow> rows = parser.parseLines(lines, 2023);

        assertThat(rows).hasSize(1);
        AfsRow row = rows.get(0);
        assertThat(row.getYear()).isEqualTo("2023");
        assertThat(row.getService()).isEqualTo("Road Transport & Safety");
        assertThat(row.getAdoptedEstimate()).isEqualTo("12500000");
        assertThat(row.getRevisedEstimate()).isEqualTo("12800000");
        assertThat(row.getActual()).isEqualTo("13100000");
    }

    @Test
    void setsYearOnEveryRow() {
        List<String> lines = List.of(
            "Road Transport & Safety    12,500,000   12,800,000   13,100,000",
            "Housing & Building         45,000,000   44,200,000   43,800,000"
        );

        List<AfsRow> rows = parser.parseLines(lines, 2022);

        assertThat(rows).allMatch(r -> r.getYear().equals("2022"));
    }

    // --- Edge cases ---

    @Test
    void skipsLinesWithUnknownServiceName() {
        List<String> lines = List.of(
            "Road Transport & Safety    12,500,000   12,800,000   13,100,000",
            "Total Expenditure          86,400,000   85,600,000   85,370,000",
            "Net Surplus / Deficit           0            0            0"
        );

        List<AfsRow> rows = parser.parseLines(lines, 2023);

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).getService()).isEqualTo("Road Transport & Safety");
    }

    @Test
    void handlesAmountsWithoutCommas() {
        List<String> lines = List.of(
            "Road Transport & Safety    12500000   12800000   13100000"
        );

        List<AfsRow> rows = parser.parseLines(lines, 2023);

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).getAdoptedEstimate()).isEqualTo("12500000");
    }

    @Test
    void handlesAmountsWithEuroSymbol() {
        List<String> lines = List.of(
            "Road Transport & Safety    €12,500,000   €12,800,000   €13,100,000"
        );

        List<AfsRow> rows = parser.parseLines(lines, 2023);

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).getAdoptedEstimate()).isEqualTo("12500000");
    }

    @Test
    void returnsEmptyListForEmptyInput() {
        assertThat(parser.parseLines(List.of(), 2023)).isEmpty();
    }

    @Test
    void returnsEmptyListWhenNoKnownServicesFound() {
        List<String> lines = List.of(
            "Some random text",
            "Another line with no service name",
            "Total: 123,456"
        );

        assertThat(parser.parseLines(lines, 2023)).isEmpty();
    }

    // --- Failure modes ---

    @Test
    void skipsMalformedLineWithFewerThanThreeNumbers() {
        List<String> lines = List.of(
            "Road Transport & Safety    12,500,000   12,800,000"  // only 2 numbers
        );

        assertThat(parser.parseLines(lines, 2023)).isEmpty();
    }

    @Test
    void doesNotThrowOnNullAmountTokens() {
        List<String> lines = List.of(
            "Road Transport & Safety"   // no numbers at all
        );

        assertThat(parser.parseLines(lines, 2023)).isEmpty();
    }

    @Test
    void parsesAgricultureRowWithInternalCommas() {
        List<String> lines = List.of(
            "Agriculture, Education, Health & Welfare  1,800,000  1,750,000  1,720,000"
        );

        List<AfsRow> rows = parser.parseLines(lines, 2023);

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).getService()).isEqualTo("Agriculture, Education, Health & Welfare");
        assertThat(rows.get(0).getActual()).isEqualTo("1720000");
    }
}
