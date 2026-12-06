
package com.risknet.dto.graph;

import java.util.List;
import java.util.Map;

public record GraphApplicantProjection(
        Map<String, Object> rootProperties,
        List<Map<String, Object>> neighbours
) {
}
