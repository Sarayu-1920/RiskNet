package com.risknet.dto.graph;

import java.util.List;

public record GraphResponse(
        List<GraphNode> nodes,
        List<GraphEdge> edges
) {
}