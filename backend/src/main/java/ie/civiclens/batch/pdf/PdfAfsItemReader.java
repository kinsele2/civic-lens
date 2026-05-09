package ie.civiclens.batch.pdf;

import ie.civiclens.batch.AfsRow;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.batch.item.ItemReader;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.List;

@Slf4j
public class PdfAfsItemReader implements ItemReader<AfsRow> {

    private final AfsParserRegistry registry;
    private final String councilSlug;
    private final int year;
    private final String classpathPath;

    private Iterator<AfsRow> iterator;

    public PdfAfsItemReader(AfsParserRegistry registry, String councilSlug, int year, String classpathPath) {
        this.registry = registry;
        this.councilSlug = councilSlug;
        this.year = year;
        this.classpathPath = classpathPath;
    }

    // Package-private constructor for testing with a pre-built row list
    PdfAfsItemReader(AfsParserRegistry registry, String councilSlug, int year, List<AfsRow> rows) {
        this.registry = registry;
        this.councilSlug = councilSlug;
        this.year = year;
        this.classpathPath = null;
        this.iterator = rows.iterator();
    }

    @Override
    public AfsRow read() throws IOException {
        if (iterator == null) {
            iterator = loadFromPdf();
        }
        return iterator.hasNext() ? iterator.next() : null;
    }

    private Iterator<AfsRow> loadFromPdf() throws IOException {
        ClassPathResource resource = new ClassPathResource(classpathPath);
        try (InputStream is = resource.getInputStream();
             PDDocument doc = Loader.loadPDF(is.readAllBytes())) {
            AfsParser parser = registry.resolve(councilSlug, year);
            List<AfsRow> rows = parser.parse(doc, year);
            log.info("PdfAfsItemReader loaded {} rows for {} {}", rows.size(), councilSlug, year);
            return rows.iterator();
        }
    }
}
