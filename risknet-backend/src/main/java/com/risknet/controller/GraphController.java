package com.risknet.controller;

import com.risknet.dto.graph.GraphResponse;
import com.risknet.service.GraphService;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/graph")
public class GraphController {

    private final GraphService graphService;

    public GraphController(GraphService graphService) {
        this.graphService = graphService;
    }

    @GetMapping("/{applicantId}")
    public GraphResponse getApplicantGraph(
            @PathVariable UUID applicantId) {
        return graphService.getApplicantGraph(applicantId);
    }
}