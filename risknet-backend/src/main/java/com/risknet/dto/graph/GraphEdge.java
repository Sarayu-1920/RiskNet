package com.risknet.dto.graph;

public record GraphEdge(
        String source,
        String target,
        String relationship,
        String sharedIdentifier
) {
}