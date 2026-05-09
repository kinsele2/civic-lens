package ie.civiclens.batch.pdf;

import ie.civiclens.batch.AfsRow;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PdfAfsItemReaderTest {

    private final StandardAfsParser standardParser = new StandardAfsParser();
    private final AfsParserRegistry registry = new AfsParserRegistry(standardParser);

    @Test
    void returnsNullWhenNoRowsAvailable() throws Exception {
        PdfAfsItemReader reader = new PdfAfsItemReader(registry, "wicklow", 2023, List.of());
        assertThat(reader.read()).isNull();
    }

    @Test
    void returnsRowsOneAtATime() throws Exception {
        AfsRow row1 = rowFor("Road Transport & Safety");
        AfsRow row2 = rowFor("Housing & Building");
        PdfAfsItemReader reader = new PdfAfsItemReader(registry, "wicklow", 2023, List.of(row1, row2));

        assertThat(reader.read()).isSameAs(row1);
        assertThat(reader.read()).isSameAs(row2);
        assertThat(reader.read()).isNull();
    }

    @Test
    void exhaustsIteratorExactlyOnce() throws Exception {
        AfsRow row = rowFor("Road Transport & Safety");
        PdfAfsItemReader reader = new PdfAfsItemReader(registry, "wicklow", 2023, List.of(row));

        reader.read();
        assertThat(reader.read()).isNull();
        assertThat(reader.read()).isNull();
    }

    private static AfsRow rowFor(String service) {
        AfsRow row = new AfsRow();
        row.setService(service);
        row.setYear("2023");
        row.setAdoptedEstimate("1000000");
        row.setRevisedEstimate("1000000");
        row.setActual("1000000");
        return row;
    }
}
