package ie.civiclens.controller;

import ie.civiclens.dto.CouncilSummaryResponse;
import ie.civiclens.service.ProjectQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/councils")
@RequiredArgsConstructor
public class CouncilController {

    private final ProjectQueryService projectQueryService;

    @GetMapping("/{slug}/summary")
    public ResponseEntity<CouncilSummaryResponse> getSummary(@PathVariable String slug) {
        return projectQueryService.getCouncilSummary(slug)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
}
