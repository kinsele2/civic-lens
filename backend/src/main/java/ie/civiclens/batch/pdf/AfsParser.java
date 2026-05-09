package ie.civiclens.batch.pdf;

import ie.civiclens.batch.AfsRow;
import org.apache.pdfbox.pdmodel.PDDocument;

import java.io.IOException;
import java.util.List;

public interface AfsParser {
    List<AfsRow> parse(PDDocument doc, int year) throws IOException;
    List<AfsRow> parseLines(List<String> lines, int year);
}
