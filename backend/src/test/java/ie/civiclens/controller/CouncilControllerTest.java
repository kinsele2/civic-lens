package ie.civiclens.controller;

import ie.civiclens.dto.CategorySummaryDto;
import ie.civiclens.dto.CouncilSummaryResponse;
import ie.civiclens.service.ProjectQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CouncilController.class)
class CouncilControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectQueryService projectQueryService;

    @Test
    void returnsSummaryForValidCouncil() throws Exception {
        var summary = new CouncilSummaryResponse(
            new CouncilSummaryResponse.CouncilDto("Wicklow County Council", "wicklow"),
            (short) 2023,
            new BigDecimal("143135752"),
            new BigDecimal("143135752"),
            List.of(
                new CategorySummaryDto("Roads", "roads", new BigDecimal("30581395"),
                    new BigDecimal("30581395"), 12, false),
                new CategorySummaryDto("Housing", "housing", new BigDecimal("25000000"),
                    new BigDecimal("26000000"), 3, true)
            )
        );

        when(projectQueryService.getCouncilSummary("wicklow")).thenReturn(Optional.of(summary));

        mockMvc.perform(get("/api/councils/wicklow/summary"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.council.name").value("Wicklow County Council"))
            .andExpect(jsonPath("$.council.slug").value("wicklow"))
            .andExpect(jsonPath("$.year").value(2023))
            .andExpect(jsonPath("$.totalActual").value(143135752))
            .andExpect(jsonPath("$.categories").isArray())
            .andExpect(jsonPath("$.categories.length()").value(2))
            .andExpect(jsonPath("$.categories[0].name").value("Roads"))
            .andExpect(jsonPath("$.categories[0].slug").value("roads"))
            .andExpect(jsonPath("$.categories[0].actual").value(30581395))
            .andExpect(jsonPath("$.categories[0].projectCount").value(12))
            .andExpect(jsonPath("$.categories[0].hasBudget").value(false))
            .andExpect(jsonPath("$.categories[1].hasBudget").value(true));
    }

    @Test
    void returns404WhenCouncilNotFound() throws Exception {
        when(projectQueryService.getCouncilSummary("unknown")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/councils/unknown/summary"))
            .andExpect(status().isNotFound());
    }
}
