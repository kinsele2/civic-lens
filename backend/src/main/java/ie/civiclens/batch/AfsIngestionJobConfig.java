package ie.civiclens.batch;

import ie.civiclens.batch.pdf.AfsParser;
import ie.civiclens.batch.pdf.AfsParserRegistry;
import ie.civiclens.batch.pdf.PdfAfsItemReader;
import ie.civiclens.model.AnnualFinancialStatement;
import ie.civiclens.repository.AnnualFinancialStatementRepository;
import ie.civiclens.repository.CategoryRepository;
import ie.civiclens.repository.CouncilRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.support.ListItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class AfsIngestionJobConfig {

    private final CouncilRepository councilRepo;
    private final CategoryRepository categoryRepo;
    private final AnnualFinancialStatementRepository afsRepo;

    @Value("${afs.council-slug:wicklow}")
    private String councilSlug;

    @Value("${afs.years:2023}")
    private String afsYears;

    @Bean
    public Job afsIngestionJob(JobRepository jobRepository, Step afsIngestionStep) {
        return new JobBuilder("afsIngestionJob", jobRepository)
            .incrementer(new RunIdIncrementer())
            .start(afsIngestionStep)
            .build();
    }

    @Bean
    public Step afsIngestionStep(JobRepository jobRepository,
                                  PlatformTransactionManager transactionManager,
                                  ListItemReader<AfsRow> afsItemReader) {
        return new StepBuilder("afsIngestionStep", jobRepository)
            .<AfsRow, AnnualFinancialStatement>chunk(50, transactionManager)
            .reader(afsItemReader)
            .processor(afsRowProcessor())
            .writer(afsItemWriter())
            .faultTolerant()
            .skip(Exception.class)
            .skipLimit(100)
            .build();
    }

    @Bean
    public ListItemReader<AfsRow> afsItemReader(AfsParserRegistry registry) throws Exception {
        List<AfsRow> allRows = new ArrayList<>();
        for (String yearStr : afsYears.split(",")) {
            int year = Integer.parseInt(yearStr.trim());
            String path = String.format("data/%s_AFS_%d.pdf", councilSlug, year);
            ClassPathResource resource = new ClassPathResource(path);
            if (!resource.exists()) {
                log.warn("AFS PDF not found, skipping: {}", path);
                continue;
            }
            try (var is = resource.getInputStream();
                 PDDocument doc = Loader.loadPDF(is.readAllBytes())) {
                AfsParser parser = registry.resolve(councilSlug, year);
                List<AfsRow> rows = parser.parse(doc, year);
                log.info("Loaded {} AFS rows for {} {}", rows.size(), councilSlug, year);
                allRows.addAll(rows);
            }
        }
        return new ListItemReader<>(allRows);
    }

    @Bean
    public AfsRowProcessor afsRowProcessor() {
        return new AfsRowProcessor(councilSlug, councilRepo, categoryRepo, new AfsCategoryMapper());
    }

    @Bean
    public ItemWriter<AnnualFinancialStatement> afsItemWriter() {
        return items -> {
            for (AnnualFinancialStatement stmt : items) {
                var existing = afsRepo.findByCouncilAndCategoryAndYear(
                    stmt.getCouncil(), stmt.getCategory(), stmt.getYear()
                );
                if (existing.isEmpty()) {
                    afsRepo.save(stmt);
                    log.debug("Saved AFS: {} {} {}", stmt.getCouncil().getSlug(),
                        stmt.getCategory().getSlug(), stmt.getYear());
                }
            }
        };
    }
}
