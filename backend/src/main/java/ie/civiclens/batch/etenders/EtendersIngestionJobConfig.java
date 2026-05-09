package ie.civiclens.batch.etenders;

import ie.civiclens.model.ContractAward;
import ie.civiclens.repository.CategoryRepository;
import ie.civiclens.repository.ContractAwardRepository;
import ie.civiclens.repository.CouncilRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.support.ListItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.List;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class EtendersIngestionJobConfig {

    private final TedApiClient tedApiClient;
    private final CouncilRepository councilRepo;
    private final CategoryRepository categoryRepo;
    private final ContractAwardRepository contractAwardRepo;

    @Value("${etenders.council-slug:wicklow}")
    private String councilSlug;

    @Value("${etenders.buyer-name:Wicklow County Council}")
    private String buyerName;

    @Bean
    public Job etendersIngestionJob(JobRepository jobRepository, Step etendersIngestionStep) {
        return new JobBuilder("etendersIngestionJob", jobRepository)
            .incrementer(new RunIdIncrementer())
            .start(etendersIngestionStep)
            .build();
    }

    @Bean
    public Step etendersIngestionStep(JobRepository jobRepository,
                                      PlatformTransactionManager transactionManager,
                                      ItemReader<TedNotice> etendersItemReader) {
        return new StepBuilder("etendersIngestionStep", jobRepository)
            .<TedNotice, ContractAward>chunk(50, transactionManager)
            .reader(etendersItemReader)
            .processor(etendersItemProcessor())
            .writer(etendersItemWriter())
            .faultTolerant()
            .skip(Exception.class)
            .skipLimit(100)
            .build();
    }

    @Bean
    @StepScope
    public ListItemReader<TedNotice> etendersItemReader() {
        List<TedNotice> notices = tedApiClient.fetchAwardNotices(buyerName);
        return new ListItemReader<>(notices);
    }

    @Bean
    public EtendersItemProcessor etendersItemProcessor() {
        return new EtendersItemProcessor(councilSlug, councilRepo, categoryRepo);
    }

    @Bean
    public ItemWriter<ContractAward> etendersItemWriter() {
        return items -> {
            for (ContractAward award : items) {
                if (contractAwardRepo.findByEtendersNoticeId(award.getEtendersNoticeId()).isEmpty()) {
                    contractAwardRepo.save(award);
                    log.debug("Saved contract award: {}", award.getEtendersNoticeId());
                } else {
                    log.debug("Skipping duplicate notice: {}", award.getEtendersNoticeId());
                }
            }
        };
    }
}
