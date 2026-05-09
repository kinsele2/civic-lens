package ie.civiclens.batch.etenders;

import ie.civiclens.model.Category;
import ie.civiclens.model.ContractAward;
import ie.civiclens.model.Council;
import ie.civiclens.repository.CategoryRepository;
import ie.civiclens.repository.CouncilRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OgpCsvProcessorTest {

    private final CouncilRepository councilRepo = mock(CouncilRepository.class);
    private final CategoryRepository categoryRepo = mock(CategoryRepository.class);

    private OgpCsvProcessor processor;

    private final Council wicklow = new Council();
    private final Category roads = new Category();

    @BeforeEach
    void setUp() {
        wicklow.setSlug("wicklow");
        roads.setSlug("roads");
        roads.setCpvPrefix("4523");

        when(councilRepo.findBySlug("wicklow")).thenReturn(Optional.of(wicklow));
        processor = new OgpCsvProcessor("Wicklow County Council", "wicklow", councilRepo, categoryRepo);
    }

    private OgpCsvRow validRow() {
        OgpCsvRow row = new OgpCsvRow();
        row.setTenderId("191209-2025");
        row.setContractingAuthority("Wicklow County Council");
        row.setContractName("R-774 Greystones Road Resurfacing");
        row.setMainCpvCode("45233140");
        row.setAwardPublished("25/09/2025");
        row.setAwardedValue("31968.00");
        row.setAwardedSuppliers("COLAS CONTRACTING LTD");
        row.setBidsReceived("3");
        row.setThresholdLevel("National");
        return row;
    }

    @Test
    void mapsRowToContractAward() throws Exception {
        when(categoryRepo.findByCpvPrefix("4523")).thenReturn(Optional.of(roads));

        ContractAward award = processor.process(validRow());

        assertThat(award).isNotNull();
        assertThat(award.getEtendersNoticeId()).isEqualTo("OGP-191209-2025");
        assertThat(award.getTitle()).isEqualTo("R-774 Greystones Road Resurfacing");
        assertThat(award.getContractorName()).isEqualTo("COLAS CONTRACTING LTD");
        assertThat(award.getAwardedAmount()).isEqualByComparingTo("31968.00");
        assertThat(award.getCouncil()).isSameAs(wicklow);
        assertThat(award.getCategory()).isSameAs(roads);
    }

    @Test
    void parsesAwardDateInDdMmYyyyFormat() throws Exception {
        when(categoryRepo.findByCpvPrefix(any())).thenReturn(Optional.empty());

        ContractAward award = processor.process(validRow());

        assertThat(award.getAwardDate()).isEqualTo(LocalDate.of(2025, 9, 25));
    }

    @Test
    void looksCategoryUpByFirstFourCpvDigits() throws Exception {
        when(categoryRepo.findByCpvPrefix("4523")).thenReturn(Optional.of(roads));

        ContractAward award = processor.process(validRow());

        assertThat(award.getCategory()).isSameAs(roads);
        verify(categoryRepo).findByCpvPrefix("4523");
    }

    @Test
    void setsCpvCodesOnAward() throws Exception {
        when(categoryRepo.findByCpvPrefix("4523")).thenReturn(Optional.of(roads));

        ContractAward award = processor.process(validRow());

        assertThat(award.getCpvCodes()).containsExactly("45233140");
    }

    @Test
    void usesKeywordFallbackWhenCpvGivesNoCategory() throws Exception {
        when(categoryRepo.findByCpvPrefix(any())).thenReturn(Optional.empty());

        Category housing = new Category();
        housing.setSlug("housing");
        when(categoryRepo.findBySlug("housing")).thenReturn(Optional.of(housing));

        OgpCsvRow row = validRow();
        row.setContractName("Design and Build of 40 Social Housing Units at Kilcoole");

        ContractAward award = processor.process(row);

        assertThat(award.getCategory()).isSameAs(housing);
    }

    @Test
    void usesRoadsKeywordFallback() throws Exception {
        when(categoryRepo.findByCpvPrefix(any())).thenReturn(Optional.empty());
        when(categoryRepo.findBySlug("roads")).thenReturn(Optional.of(roads));

        OgpCsvRow row = validRow();
        row.setMainCpvCode(null);
        row.setContractName("Arklow Flood Relief Scheme - Main Bridge Works Contract");

        ContractAward award = processor.process(row);

        assertThat(award.getCategory()).isSameAs(roads);
    }

    @Test
    void setsNullCategoryWhenNeitherCpvNorKeywordMatches() throws Exception {
        when(categoryRepo.findByCpvPrefix(any())).thenReturn(Optional.empty());
        when(categoryRepo.findBySlug(any())).thenReturn(Optional.empty());

        OgpCsvRow row = validRow();
        row.setContractName("Supply of Office Furniture and Equipment");

        ContractAward award = processor.process(row);

        assertThat(award).isNotNull();
        assertThat(award.getCategory()).isNull();
    }

    @Test
    void treatsNullStringSupplierAsNullContractorName() throws Exception {
        when(categoryRepo.findByCpvPrefix(any())).thenReturn(Optional.empty());

        OgpCsvRow row = validRow();
        row.setAwardedSuppliers("NULL");

        ContractAward award = processor.process(row);

        assertThat(award).isNotNull();
        assertThat(award.getContractorName()).isNull();
    }

    @Test
    void skipsRowWithWrongCouncilName() throws Exception {
        OgpCsvRow row = validRow();
        row.setContractingAuthority("Cork City Council");

        assertThat(processor.process(row)).isNull();
        verifyNoInteractions(councilRepo);
    }

    @Test
    void skipsRowWithBlankAwardPublishedDate() throws Exception {
        OgpCsvRow row = validRow();
        row.setAwardPublished("");

        assertThat(processor.process(row)).isNull();
    }

    @Test
    void skipsRowWithNullAwardPublishedDate() throws Exception {
        OgpCsvRow row = validRow();
        row.setAwardPublished(null);

        assertThat(processor.process(row)).isNull();
    }

    @Test
    void skipsRowWithNullStringAwardPublishedDate() throws Exception {
        OgpCsvRow row = validRow();
        row.setAwardPublished("NULL");

        assertThat(processor.process(row)).isNull();
    }

    @Test
    void skipsRowWithZeroAwardedValue() throws Exception {
        OgpCsvRow row = validRow();
        row.setAwardedValue("0");

        assertThat(processor.process(row)).isNull();
    }

    @Test
    void skipsRowWithNegativeAwardedValue() throws Exception {
        OgpCsvRow row = validRow();
        row.setAwardedValue("-100");

        assertThat(processor.process(row)).isNull();
    }

    @Test
    void skipsRowWithBlankAwardedValue() throws Exception {
        OgpCsvRow row = validRow();
        row.setAwardedValue("");

        assertThat(processor.process(row)).isNull();
    }

    @Test
    void skipsRowWithNullAwardedValue() throws Exception {
        OgpCsvRow row = validRow();
        row.setAwardedValue(null);

        assertThat(processor.process(row)).isNull();
    }

    @Test
    void skipsWhenCouncilNotFoundInRepository() throws Exception {
        when(councilRepo.findBySlug("wicklow")).thenReturn(Optional.empty());

        assertThat(processor.process(validRow())).isNull();
    }

    @Test
    void prefixesNoticeIdWithOgp() throws Exception {
        when(categoryRepo.findByCpvPrefix(any())).thenReturn(Optional.empty());

        OgpCsvRow row = validRow();
        row.setTenderId("999-2024");

        ContractAward award = processor.process(row);

        assertThat(award.getEtendersNoticeId()).isEqualTo("OGP-999-2024");
    }
}
