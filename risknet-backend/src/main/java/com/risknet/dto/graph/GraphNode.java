package com.risknet.dto.graph;

import java.util.UUID;

public record GraphNode(
        String id,
        String label,
        UUID applicantId,
        String externalApplicantId,
        String riskLevel,
        boolean root
) {
}