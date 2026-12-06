package com.risknet.service;

import com.risknet.dto.graph.GraphApplicantProjection;
import com.risknet.dto.graph.GraphEdge;
import com.risknet.dto.graph.GraphNode;
import com.risknet.dto.graph.GraphResponse;
import com.risknet.entity.Applicant;
import com.risknet.exception.ResourceNotFoundException;
import com.risknet.repository.ApplicantRepository;
import com.risknet.repository.GraphRepository;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class GraphService {

    private final ApplicantRepository applicantRepository;
    private final GraphRepository graphRepository;
    private final NamedParameterJdbcTemplate jdbcTemplate;

    public GraphService(
            ApplicantRepository applicantRepository,
            GraphRepository graphRepository,
            NamedParameterJdbcTemplate jdbcTemplate) {
        this.applicantRepository = applicantRepository;
        this.graphRepository = graphRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public GraphResponse getApplicantGraph(UUID applicantId) {

        Applicant rootApplicant = applicantRepository.findById(applicantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Applicant not found: " + applicantId));

        String rootExternalId = rootApplicant.getApplicantExternalId();

        if (rootExternalId == null || rootExternalId.isBlank()) {
            throw new ResourceNotFoundException(
                    "Applicant has no Neo4j mapping: " + applicantId);
        }

        GraphApplicantProjection projection =
                graphRepository.findApplicantGraph(rootExternalId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Applicant not found in graph: " + applicantId));

        Map<String, Object> rootProperties = projection.rootProperties();

        String actualRootExternalId =
                String.valueOf(rootProperties.get("ApplicantID"));

        List<Map<String, Object>> neighbourData = projection.neighbours();

        Set<String> externalIds = new HashSet<>();
        externalIds.add(actualRootExternalId);

        for (Map<String, Object> neighbour : neighbourData) {
            Map<String, Object> properties =
                    (Map<String, Object>) neighbour.get("properties");

            externalIds.add(String.valueOf(properties.get("ApplicantID")));
        }

        List<Applicant> applicants =
                applicantRepository.findAllByApplicantExternalIdIn(externalIds);

        Map<String, Applicant> applicantByExternalId = applicants.stream()
                .collect(Collectors.toMap(
                        Applicant::getApplicantExternalId,
                        applicant -> applicant
                ));

        Set<UUID> applicantIds = applicants.stream()
                .map(Applicant::getApplicantId)
                .collect(Collectors.toSet());

        Map<UUID, String> riskLevels = fetchRiskLevels(applicantIds);

        List<GraphNode> nodes = new ArrayList<>();
        List<GraphEdge> edges = new ArrayList<>();

        Applicant mappedRoot = applicantByExternalId.get(actualRootExternalId);

        if (mappedRoot == null) {
            throw new ResourceNotFoundException(
                    "PostgreSQL mapping not found for graph applicant: "
                            + actualRootExternalId);
        }

        nodes.add(toNode(mappedRoot, riskLevels, true));

        for (Map<String, Object> neighbour : neighbourData) {

            Map<String, Object> properties =
                    (Map<String, Object>) neighbour.get("properties");

            String neighbourExternalId =
                    String.valueOf(properties.get("ApplicantID"));

            Applicant neighbourApplicant =
                    applicantByExternalId.get(neighbourExternalId);

            if (neighbourApplicant == null) {
                continue;
            }

            nodes.add(toNode(neighbourApplicant, riskLevels, false));

            addEdges(
                    edges,
                    mappedRoot.getApplicantId().toString(),
                    neighbourApplicant.getApplicantId().toString(),
                    neighbour.get("sharedDeviceIds"),
                    "SHARES_DEVICE"
            );

            addEdges(
                    edges,
                    mappedRoot.getApplicantId().toString(),
                    neighbourApplicant.getApplicantId().toString(),
                    neighbour.get("sharedIpAddresses"),
                    "SHARES_IP"
            );
        }

        return new GraphResponse(nodes, edges);
    }

    private Map<UUID, String> fetchRiskLevels(Set<UUID> applicantIds) {

        if (applicantIds.isEmpty()) {
            return Collections.emptyMap();
        }

        String sql = """
                SELECT applicant_id, risk_level
                FROM risk_assessment
                WHERE applicant_id IN (:applicantIds)
                """;

        MapSqlParameterSource parameters =
                new MapSqlParameterSource("applicantIds", applicantIds);

        return jdbcTemplate.query(sql, parameters, resultSet -> {
            Map<UUID, String> result = new HashMap<>();

            while (resultSet.next()) {
                result.put(
                        resultSet.getObject("applicant_id", UUID.class),
                        resultSet.getString("risk_level")
                );
            }

            return result;
        });
    }

    private GraphNode toNode(
            Applicant applicant,
            Map<UUID, String> riskLevels,
            boolean root) {

        return new GraphNode(
                applicant.getApplicantId().toString(),
                applicant.getName(),
                applicant.getApplicantId(),
                applicant.getApplicantExternalId(),
                riskLevels.get(applicant.getApplicantId()),
                root
        );
    }

    private void addEdges(
            List<GraphEdge> edges,
            String rootExternalId,
            String neighbourExternalId,
            Object identifiers,
            String relationship) {

        if (!(identifiers instanceof Collection<?> values)) {
            return;
        }

        for (Object identifier : values) {
            edges.add(new GraphEdge(
                    rootExternalId,
                    neighbourExternalId,
                    relationship,
                    String.valueOf(identifier)
            ));
        }
    }
}