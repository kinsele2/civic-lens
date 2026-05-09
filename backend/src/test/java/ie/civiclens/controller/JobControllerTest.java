package ie.civiclens.controller;

import org.junit.jupiter.api.Test;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobExecutionAlreadyRunningException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(JobController.class)
class JobControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JobLauncher jobLauncher;

    @MockitoBean(name = "afsIngestionJob")
    private Job afsIngestionJob;

    @Test
    void triggersAfsIngestionJobAndReturns202() throws Exception {
        JobExecution execution = mock(JobExecution.class);
        when(execution.getId()).thenReturn(1L);
        when(execution.getStatus()).thenReturn(BatchStatus.STARTED);
        when(jobLauncher.run(eq(afsIngestionJob), any(JobParameters.class))).thenReturn(execution);

        mockMvc.perform(post("/api/jobs/afs-ingestion"))
            .andExpect(status().isAccepted())
            .andExpect(jsonPath("$.jobName").value("afsIngestionJob"))
            .andExpect(jsonPath("$.executionId").value(1))
            .andExpect(jsonPath("$.status").value("STARTED"));
    }

    @Test
    void returns404ForUnknownJobName() throws Exception {
        mockMvc.perform(post("/api/jobs/not-a-real-job"))
            .andExpect(status().isNotFound());
    }

    @Test
    void returns409WhenJobAlreadyRunning() throws Exception {
        when(jobLauncher.run(eq(afsIngestionJob), any(JobParameters.class)))
            .thenThrow(new JobExecutionAlreadyRunningException("already running"));

        mockMvc.perform(post("/api/jobs/afs-ingestion"))
            .andExpect(status().isConflict());
    }
}
