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
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class EtendersItemProcessorTest {

    private final CouncilRepository councilRepo = mock(CouncilRepository.class);
    private final CategoryRepository categoryRepo = mock(CategoryRepository.class);

    private EtendersItemProcessor processor;

    private final Council wicklow = new Council();
    private final Category roads = new Category();

    @BeforeEach
    void setUp() {
        wicklow.setSlug("wicklow");
        roads.setSlug("roads");
        roads.setCpvPrefix("4523");

        when(councilRepo.findBySlug("wicklow")).thenReturn(Optional.of(wicklow));
        processor = new EtendersItemProcessor("wicklow", councilRepo, categoryRepo);
    }

    @Test
    void mapsNoticeToContractAward() throws Exception {
        when(categoryRepo.findByCpvPrefix("4523")).thenReturn(Optional.of(roads));

        TedNotice notice = new TedNotice(
            "191209-2025",
            "R-774 Greystones road repair",
            "COLAS CONTRACTING LTD",
            new BigDecimal("31968"),
            List.of("45233222"),
            "2025-03-25",
            null,
            null
        );

        ContractAward award = processor.process(notice);

        assertThat(award).isNotNull();
        assertThat(award.getEtendersNoticeId()).isEqualTo("191209-2025");
        assertThat(award.getTitle()).isEqualTo("R-774 Greystones road repair");
        assertThat(award.getContractorName()).isEqualTo("COLAS CONTRACTING LTD");
        assertThat(award.getAwardedAmount()).isEqualByComparingTo("31968");
        assertThat(award.getCouncil()).isSameAs(wicklow);
        assertThat(award.getCategory()).isSameAs(roads);
        assertThat(award.getCpvCodes()).containsExactly("45233222");
    }

    @Test
    void mapsPublicationDateToAwardDate() throws Exception {
        when(categoryRepo.findByCpvPrefix(any())).thenReturn(Optional.empty());

        TedNotice notice = new TedNotice("pub-001", "title", "Contractor", BigDecimal.ONE,
            List.of("45000000"), "2024-06-15", null, null);

        ContractAward award = processor.process(notice);

        assertThat(award.getAwardDate()).isEqualTo(LocalDate.of(2024, 6, 15));
    }

    @Test
    void mapsStartAndEndDates() throws Exception {
        when(categoryRepo.findByCpvPrefix(any())).thenReturn(Optional.empty());

        TedNotice notice = new TedNotice("pub-002", "title", "Contractor", BigDecimal.ONE,
            List.of("45000000"), "2024-01-01", "2024-02-01", "2025-02-01");

        ContractAward award = processor.process(notice);

        assertThat(award.getStartDate()).isEqualTo(LocalDate.of(2024, 2, 1));
        assertThat(award.getPlannedEndDate()).isEqualTo(LocalDate.of(2025, 2, 1));
    }

    @Test
    void mapsUnknownCpvToNullCategory() throws Exception {
        when(categoryRepo.findByCpvPrefix(any())).thenReturn(Optional.empty());

        TedNotice notice = new TedNotice("pub-003", "title", "Contractor", BigDecimal.ONE,
            List.of("73000000"), "2024-01-01", null, null);

        ContractAward award = processor.process(notice);

        assertThat(award.getCategory()).isNull();
    }

    @Test
    void returnsNullForNoticeWithoutContractor() throws Exception {
        TedNotice notice = new TedNotice("pub-004", "title", null, BigDecimal.ONE,
            List.of("45233222"), "2024-01-01", null, null);

        assertThat(processor.process(notice)).isNull();
    }

    @Test
    void returnsNullWhenCouncilNotFound() throws Exception {
        when(councilRepo.findBySlug("wicklow")).thenReturn(Optional.empty());

        TedNotice notice = new TedNotice("pub-005", "title", "Contractor", BigDecimal.ONE,
            List.of("45233222"), "2024-01-01", null, null);

        assertThat(processor.process(notice)).isNull();
    }

    @Test
    void looksCategoryUpByFirstFourCpvDigits() throws Exception {
        when(categoryRepo.findByCpvPrefix("4523")).thenReturn(Optional.of(roads));

        TedNotice notice = new TedNotice("pub-006", "title", "Contractor", BigDecimal.ONE,
            List.of("45233140"), "2024-01-01", null, null);

        ContractAward award = processor.process(notice);

        assertThat(award.getCategory()).isSameAs(roads);
    }
}
