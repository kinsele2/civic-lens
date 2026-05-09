package ie.civiclens.batch.etenders;

import com.opencsv.bean.CsvToBean;
import com.opencsv.bean.CsvToBeanBuilder;
import ie.civiclens.model.ContractAward;
import ie.civiclens.repository.CategoryRepository;
import ie.civiclens.repository.ContractAwardRepository;
import ie.civiclens.repository.CouncilRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.support.ListItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.io.BufferedReader;
import java.io.FileReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class EtendersNationalIngestionJobConfig {

    private final CouncilRepository councilRepo;
    private final CategoryRepository categoryRepo;
    private final ContractAwardRepository contractAwardRepo;

    @Value("${etenders.national.council-name}")
    private String councilName;

    @Value("${etenders.national.council-slug}")
    private String councilSlug;

    @Bean
    public Job etendersNationalIngestionJob(JobRepository jobRepository, Step etendersNationalStep) {
        return new JobBuilder("etendersNationalIngestionJob", jobRepository)
            .incrementer(new RunIdIncrementer())
            .start(etendersNationalStep)
            .build();
    }

    @Bean
    public Step etendersNationalStep(JobRepository jobRepository,
                                     PlatformTransactionManager transactionManager,
                                     ItemReader<OgpCsvRow> ogpCsvReader) {
        return new StepBuilder("etendersNationalStep", jobRepository)
            .<OgpCsvRow, ContractAward>chunk(50, transactionManager)
            .reader(ogpCsvReader)
            .processor(ogpCsvProcessor())
            .writer(ogpCsvWriter())
            .build();
    }

    @Bean
    @StepScope
    public ListItemReader<OgpCsvRow> ogpCsvReader(
            @Value("${etenders.national.csv-path}") String csvPath,
            @Value("${etenders.national.council-name}") String councilName) throws Exception {

        log.info("Loading OGP CSV from {}", csvPath);

        try (BufferedReader reader = new BufferedReader(
                new FileReader(csvPath, StandardCharsets.UTF_8))) {

            // Strip BOM if present (﻿ = UTF-8 byte order mark)
            reader.mark(1);
            if (reader.read() != '﻿') {
                reader.reset();
            }

            CsvToBean<OgpCsvRow> csvToBean = new CsvToBeanBuilder<OgpCsvRow>(reader)
                .withType(OgpCsvRow.class)
                .withIgnoreLeadingWhiteSpace(true)
                .withIgnoreEmptyLine(true)
                .build();

            List<OgpCsvRow> rows = csvToBean.parse().stream()
                .filter(row -> councilName.equals(row.getContractingAuthority()))
                .toList();

            log.info("Loaded {} rows for council '{}'", rows.size(), councilName);
            return new ListItemReader<>(rows);
        }
    }

    @Bean
    public ItemProcessor<OgpCsvRow, ContractAward> ogpCsvProcessor() {
        return new OgpCsvProcessor(councilName, councilSlug, councilRepo, categoryRepo);
    }

    @Bean
    public ItemWriter<ContractAward> ogpCsvWriter() {
        return items -> {
            for (ContractAward award : items) {
                var existing = contractAwardRepo.findByEtendersNoticeId(award.getEtendersNoticeId());
                if (existing.isEmpty()) {
                    contractAwardRepo.save(award);
                } else {
                    // Update fields that may have been refined (e.g. category from keyword fallback)
                    ContractAward stored = existing.get();
                    stored.setCategory(award.getCategory());
                    stored.setCpvCodes(award.getCpvCodes());
                    stored.setContractorName(award.getContractorName());
                    contractAwardRepo.save(stored);
                }
            }
        };
    }
}
