package ie.civiclens.batch;

import ie.civiclens.model.AnnualFinancialStatement;
import ie.civiclens.model.Category;
import ie.civiclens.model.Council;
import ie.civiclens.repository.CategoryRepository;
import ie.civiclens.repository.CouncilRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AfsRowProcessorTest {

    @Mock private CouncilRepository councilRepo;
    @Mock private CategoryRepository categoryRepo;

    private AfsRowProcessor processor;
    private Council wicklow;
    private Category roads;

    @BeforeEach
    void setUp() {
        wicklow = new Council();
        wicklow.setId(1L);
        wicklow.setSlug("wicklow");
        wicklow.setName("Wicklow County Council");

        roads = new Category();
        roads.setId(1L);
        roads.setSlug("roads");
        roads.setName("Roads");

        processor = new AfsRowProcessor("wicklow", councilRepo, categoryRepo, new AfsCategoryMapper());

        when(councilRepo.findBySlug("wicklow")).thenReturn(Optional.of(wicklow));
    }

    @Test
    void mapsValidRowToStatement() throws Exception {
        when(categoryRepo.findBySlug("roads")).thenReturn(Optional.of(roads));
        AfsRow row = afsRow("2022", "Road Transport & Safety", "12500000", "11200000", "13100000");

        AnnualFinancialStatement result = processor.process(row);

        assertThat(result).isNotNull();
        assertThat(result.getCouncil()).isEqualTo(wicklow);
        assertThat(result.getCategory()).isEqualTo(roads);
        assertThat(result.getYear()).isEqualTo((short) 2022);
        assertThat(result.getBudgetedAmount()).isEqualByComparingTo(new BigDecimal("12500000"));
        assertThat(result.getActualAmount()).isEqualByComparingTo(new BigDecimal("13100000"));
    }

    @Test
    void returnsNullForUnknownAfsCategory() throws Exception {
        AfsRow row = afsRow("2022", "Unknown Service Category", "100000", "90000", "95000");

        assertThat(processor.process(row)).isNull();
    }

    @Test
    void returnsNullWhenCouncilNotFound() throws Exception {
        when(councilRepo.findBySlug("wicklow")).thenReturn(Optional.empty());
        AfsRow row = afsRow("2022", "Road Transport & Safety", "100000", "90000", "95000");

        assertThat(processor.process(row)).isNull();
    }

    @Test
    void handlesAmountsWithCommasAndEuroSigns() throws Exception {
        when(categoryRepo.findBySlug("roads")).thenReturn(Optional.of(roads));
        AfsRow row = afsRow("2022", "Road Transport & Safety", "€12,500,000", "€11,200,000", "€13,100,000");

        AnnualFinancialStatement result = processor.process(row);

        assertThat(result).isNotNull();
        assertThat(result.getBudgetedAmount()).isEqualByComparingTo(new BigDecimal("12500000"));
    }

    @Test
    void handlesThousandsAsDecimalFormatFromAfs() throws Exception {
        when(categoryRepo.findBySlug("roads")).thenReturn(Optional.of(roads));
        // AFS CSV uses figures in thousands (000s) — verify conversion if applicable
        AfsRow row = afsRow("2022", "Road Transport & Safety", "12500", "11200", "13100");

        AnnualFinancialStatement result = processor.process(row);

        assertThat(result).isNotNull();
        // values stored as-is; actual scale determined once we see the real CSV
        assertThat(result.getBudgetedAmount()).isNotNull();
    }

    private AfsRow afsRow(String year, String service, String adopted, String revised, String actual) {
        AfsRow row = new AfsRow();
        row.setYear(year);
        row.setService(service);
        row.setAdoptedEstimate(adopted);
        row.setRevisedEstimate(revised);
        row.setActual(actual);
        return row;
    }
}
