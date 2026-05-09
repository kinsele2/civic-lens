package ie.civiclens.batch.pdf;

import ie.civiclens.batch.AfsCategoryMapper;
import ie.civiclens.batch.AfsRow;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Component
public class StandardAfsParser implements AfsParser {

    // Number token: optional € prefix, digits and commas, no parentheses (skip negatives)
    private static final Pattern NUMBER_TOKEN = Pattern.compile("^[€]?[\\d,]+$");

    private final AfsCategoryMapper categoryMapper = new AfsCategoryMapper();

    @Override
    public List<AfsRow> parse(PDDocument doc, int year) throws IOException {
        PDFTextStripper stripper = new PDFTextStripper();
        String fullText = stripper.getText(doc);

        if (fullText == null || fullText.isBlank()) {
            log.warn("PDF text extraction returned empty content");
            return List.of();
        }

        List<String> lines = Arrays.stream(fullText.split("\\r?\\n"))
            .map(String::strip)
            .filter(l -> !l.isBlank())
            .collect(Collectors.toList());

        return parseLines(lines, year);
    }

    @Override
    public List<AfsRow> parseLines(List<String> lines, int year) {
        List<AfsRow> rows = new ArrayList<>();

        for (String line : lines) {
            AfsRow row = tryParseLabelFirst(line, year);
            if (row == null) row = tryParseLabelLast(line, year);
            if (row != null) {
                rows.add(row);
            }
        }

        return rows;
    }

    /**
     * Handles "label-first" format used in older/synthetic CSVs:
     *   Road Transport & Safety    12,500,000   12,800,000   13,100,000
     */
    private AfsRow tryParseLabelFirst(String line, int year) {
        String matchedLabel = findLabelAtStart(line);
        if (matchedLabel == null) return null;

        String remainder = line.substring(matchedLabel.length()).strip();
        List<String> numbers = extractNumbers(remainder);

        if (numbers.size() < 3) {
            log.debug("Label-first: fewer than 3 tokens after label, skipping: '{}'", line);
            return null;
        }

        AfsRow row = new AfsRow();
        row.setYear(String.valueOf(year));
        row.setService(matchedLabel);
        row.setAdoptedEstimate(numbers.get(0));
        row.setRevisedEstimate(numbers.get(1));
        row.setActual(numbers.get(2));
        return row;
    }

    /**
     * Handles the DHLGH standard AFS Statement of Comprehensive Income format:
     *   47,996,495  47,092,758  903,736 (1,289,084)Housing and Building
     * Columns: Gross Expenditure | Income | Net Expenditure 2023 | Net Expenditure 2022 | Division
     * Maps gross expenditure → actual, net expenditure → revisedEstimate (budget placeholder).
     */
    private AfsRow tryParseLabelLast(String line, int year) {
        String matchedLabel = findLabelAtEnd(line);
        if (matchedLabel == null) return null;

        String prefix = line.substring(0, line.length() - matchedLabel.length()).strip();
        List<String> numbers = extractNumbers(prefix);

        if (numbers.size() < 2) {
            log.debug("Label-last: fewer than 2 numeric tokens before label, skipping: '{}'", line);
            return null;
        }

        // col 0 = Gross Expenditure (total actual spend)
        // col 1 = Income received (grants/charges)
        // col 2 = Net Expenditure 2023 (cost funded from rates/LPT) — if present
        String grossExpenditure = numbers.get(0);
        String netExpenditure = numbers.size() >= 3 ? numbers.get(2) : grossExpenditure;

        AfsRow row = new AfsRow();
        row.setYear(String.valueOf(year));
        row.setService(matchedLabel);
        row.setAdoptedEstimate(grossExpenditure); // placeholder until Note 16 parsing is added
        row.setRevisedEstimate(netExpenditure);
        row.setActual(grossExpenditure);
        return row;
    }

    private String findLabelAtStart(String line) {
        for (String label : AfsCategoryMapper.KNOWN_LABELS) {
            if (line.toLowerCase().startsWith(label.toLowerCase())) {
                return line.substring(0, label.length());
            }
        }
        return null;
    }

    private String findLabelAtEnd(String line) {
        String lineLower = line.toLowerCase();
        // Check all known labels AND the variant forms in the mapper
        for (String label : AfsCategoryMapper.ALL_PDF_LABELS) {
            if (lineLower.endsWith(label.toLowerCase())) {
                // Return the canonical form from the original line
                return line.substring(line.length() - label.length());
            }
        }
        return null;
    }

    private List<String> extractNumbers(String text) {
        return Arrays.stream(text.split("\\s+"))
            .filter(t -> NUMBER_TOKEN.matcher(t).matches())
            .map(t -> t.replaceAll("[€,]", ""))
            .filter(t -> !t.isBlank())
            .collect(Collectors.toList());
    }
}
