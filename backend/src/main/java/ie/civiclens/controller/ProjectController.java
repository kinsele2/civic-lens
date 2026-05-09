package ie.civiclens.controller;

import ie.civiclens.dto.ProjectsResponse;
import ie.civiclens.service.ProjectQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectQueryService projectQueryService;

    @GetMapping("/councils/{councilSlug}/categories/{categorySlug}/projects")
    public ResponseEntity<ProjectsResponse> getProjects(
        @PathVariable String councilSlug,
        @PathVariable String categorySlug
    ) {
        return projectQueryService.findProjects(councilSlug, categorySlug)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
}
