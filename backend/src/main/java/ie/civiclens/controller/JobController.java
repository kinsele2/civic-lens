package ie.civiclens.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobExecutionAlreadyRunningException;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobController {

    private static final Map<String, String> JOB_NAMES = Map.of(
        "afs-ingestion",      "afsIngestionJob",
        "etenders-ingestion", "etendersIngestionJob",
        "etenders-national",  "etendersNationalIngestionJob",
        "matching",           "afsEtendersMatchingJob"
    );

    private final JobLauncher jobLauncher;
    private final ApplicationContext context;

    @PostMapping("/{jobSlug}")
    public ResponseEntity<?> trigger(@PathVariable String jobSlug) {
        String jobBeanName = JOB_NAMES.get(jobSlug);
        if (jobBeanName == null) {
            return ResponseEntity.notFound().build();
        }

        Job job;
        try {
            job = context.getBean(jobBeanName, Job.class);
        } catch (Exception e) {
            log.warn("Job bean '{}' not found in context", jobBeanName);
            return ResponseEntity.notFound().build();
        }

        JobParameters params = new JobParametersBuilder()
            .addLong("run.id", System.currentTimeMillis())
            .toJobParameters();

        try {
            JobExecution execution = jobLauncher.run(job, params);
            log.info("Launched job '{}', executionId={}, status={}", jobBeanName, execution.getId(), execution.getStatus());
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of(
                "jobName", jobBeanName,
                "executionId", execution.getId(),
                "status", execution.getStatus().toString()
            ));
        } catch (JobExecutionAlreadyRunningException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", "Job is already running: " + jobBeanName));
        } catch (Exception e) {
            log.error("Failed to launch job '{}'", jobBeanName, e);
            return ResponseEntity.internalServerError()
                .body(Map.of("error", "Failed to launch job: " + e.getMessage()));
        }
    }
}
