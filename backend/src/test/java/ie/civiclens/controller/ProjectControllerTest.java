package ie.civiclens.controller;

import ie.civiclens.dto.ProjectsResponse;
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

@WebMvcTest(ProjectController.class)
class ProjectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectQueryService projectQueryService;

    @Test
    void returnsProjectsForValidCouncilAndCategory() throws Exception {
        var response = new ProjectsResponse(
            new ProjectsResponse.CouncilDto("Wicklow County Council", "wicklow"),
            new ProjectsResponse.CategoryDto("Roads", "roads"),
            new ProjectsResponse.AfsDto((short) 2022, new BigDecimal("12500000"), new BigDecimal("13100000")),
            List.of(
                new ProjectsResponse.ProjectDto(1L, "N11 Resurfacing", "etenders",
                    "NOT-001", "Roadstone Ltd", List.of("45233140"),
                    new BigDecimal("450000"), new BigDecimal("460000"),
                    new BigDecimal("10000"), new BigDecimal("2.17"),
                    new BigDecimal("0.850"), null, null, null, "active", 4)
            )
        );

        when(projectQueryService.findProjects("wicklow", "roads"))
            .thenReturn(Optional.of(response));

        mockMvc.perform(get("/api/councils/wicklow/categories/roads/projects"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.council.slug").value("wicklow"))
            .andExpect(jsonPath("$.category.slug").value("roads"))
            .andExpect(jsonPath("$.afs.budgeted").value(12500000))
            .andExpect(jsonPath("$.projects").isArray())
            .andExpect(jsonPath("$.projects[0].title").value("N11 Resurfacing"))
            .andExpect(jsonPath("$.projects[0].contractor").value("Roadstone Ltd"));
    }

    @Test
    void returns404WhenCouncilNotFound() throws Exception {
        when(projectQueryService.findProjects("unknown", "roads"))
            .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/councils/unknown/categories/roads/projects"))
            .andExpect(status().isNotFound());
    }

    @Test
    void returns404WhenCategoryNotFound() throws Exception {
        when(projectQueryService.findProjects("wicklow", "nonexistent"))
            .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/councils/wicklow/categories/nonexistent/projects"))
            .andExpect(status().isNotFound());
    }

    @Test
    void returnsEmptyProjectListWhenNoContractsYet() throws Exception {
        var response = new ProjectsResponse(
            new ProjectsResponse.CouncilDto("Wicklow County Council", "wicklow"),
            new ProjectsResponse.CategoryDto("Roads", "roads"),
            new ProjectsResponse.AfsDto((short) 2022, new BigDecimal("12500000"), new BigDecimal("13100000")),
            List.of()
        );

        when(projectQueryService.findProjects("wicklow", "roads"))
            .thenReturn(Optional.of(response));

        mockMvc.perform(get("/api/councils/wicklow/categories/roads/projects"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.projects").isArray())
            .andExpect(jsonPath("$.projects").isEmpty());
    }
}
