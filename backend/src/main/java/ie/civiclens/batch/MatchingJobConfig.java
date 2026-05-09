package ie.civiclens.batch;

import ie.civiclens.model.ActualSpend;
import ie.civiclens.model.AnnualFinancialStatement;
import ie.civiclens.model.ContractAward;
import ie.civiclens.repository.ActualSpendRepository;
import ie.civiclens.repository.AnnualFinancialStatementRepository;
import ie.civiclens.repository.ContractAwardRepository;
import ie.civiclens.repository.CouncilRepository;
import ie.civiclens.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.support.ListItemReader;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class MatchingJobConfig {

    private final CouncilRepository councilRepo;
    private final CategoryRepository categoryRepo;
    private final ContractAwardRepository contractAwardRepo;
    private final AnnualFinancialStatementRepository afsRepo;
    private final ActualSpendRepository actualSpendRepo;
    private final MatchConfidenceCalculator confidenceCalc;

    @Bean
    public Job afsEtendersMatchingJob(JobRepository jobRepository, Step matchingStep) {
        return new JobBuilder("afsEtendersMatchingJob", jobRepository)
            .incrementer(new RunIdIncrementer())
            .start(matchingStep)
            .build();
    }

    @Bean
    public Step matchingStep(JobRepository jobRepository,
                              PlatformTransactionManager transactionManager,
                              ItemReader<ContractAward> contractAwardReader) {
        return new StepBuilder("matchingStep", jobRepository)
            .<ContractAward, ActualSpend>chunk(20, transactionManager)
            .reader(contractAwardReader)
            .processor(matchingProcessor())
            .writer(actualSpendWriter())
            .build();
    }

    @Bean
    @StepScope
    public ListItemReader<ContractAward> contractAwardReader() {
        var wicklow = councilRepo.findBySlug("wicklow").orElseThrow();
        List<ContractAward> awards = contractAwardRepo.findByCouncil(wicklow);
        return new ListItemReader<>(awards);
    }

    @Bean
    public ItemProcessor<ContractAward, ActualSpend> matchingProcessor() {
        return contract -> {
            if (contract.getCategory() == null || contract.getAwardedAmount() == null) {
                return null;
            }

            var year = contract.getAwardDate() != null
                ? (short) contract.getAwardDate().getYear()
                : (short) (contract.getStartDate() != null ? contract.getStartDate().getYear() : 0);

            if (year == 0) return null;

            var afsOpt = afsRepo.findByCouncilAndCategoryAndYear(
                contract.getCouncil(), contract.getCategory(), year
            );

            if (afsOpt.isEmpty()) {
                log.debug("No AFS match for contract {}", contract.getEtendersNoticeId());
                return null;
            }

            AnnualFinancialStatement afs = afsOpt.get();
            int contractCount = contractAwardRepo.findByCouncilAndCategory(
                contract.getCouncil(), contract.getCategory()
            ).size();

            BigDecimal confidence = confidenceCalc.compute(
                contract.getAwardedAmount(),
                afs.getActualAmount(),
                Math.max(contractCount, 1)
            );

            var spend = new ActualSpend();
            spend.setContractAward(contract);
            spend.setActualAmount(afs.getActualAmount()
                .divide(BigDecimal.valueOf(Math.max(contractCount, 1)),
                    java.math.MathContext.DECIMAL64));
            spend.setSourceRef(afs.getSourceRef());
            spend.setSourceType(ActualSpend.SourceType.AFS);
            spend.setMatchConfidence(confidence);

            if (contract.getAwardedAmount() != null && spend.getActualAmount() != null) {
                BigDecimal variance = contract.getAwardedAmount().subtract(spend.getActualAmount());
                spend.setVarianceAmount(variance);
                if (spend.getActualAmount().compareTo(BigDecimal.ZERO) != 0) {
                    spend.setVariancePct(variance.divide(spend.getActualAmount(),
                        new java.math.MathContext(6, java.math.RoundingMode.HALF_UP))
                        .multiply(new BigDecimal("100")));
                }
            }

            return spend;
        };
    }

    @Bean
    public ItemWriter<ActualSpend> actualSpendWriter() {
        return items -> {
            for (ActualSpend spend : items) {
                var existing = actualSpendRepo.findByContractAward(spend.getContractAward());
                if (existing.isEmpty()) {
                    actualSpendRepo.save(spend);
                }
            }
        };
    }
}
