
package com.risknet.repository;

import com.risknet.dto.graph.GraphApplicantProjection;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class GraphRepository {

    private static final String GRAPH_QUERY = """
            MATCH (root:Applicant {ApplicantID: $externalId})

            CALL {
                WITH root
                MATCH (root)-[:USES_DEVICE]->(d:Device)
                      <-[:USES_DEVICE]-(neighbor:Applicant)
                WHERE neighbor <> root
                RETURN neighbor,
                       collect(DISTINCT d.DeviceID) AS deviceIds,
                       [] AS ipAddresses

                UNION ALL

                WITH root
                MATCH (root)-[:USES_IP]->(ip:IP)
                      <-[:USES_IP]-(neighbor:Applicant)
                WHERE neighbor <> root
                RETURN neighbor,
                       [] AS deviceIds,
                       collect(DISTINCT ip.IPAddress) AS ipAddresses
            }

            WITH root, neighbor,
                 reduce(acc = [], items IN collect(deviceIds) |
                     acc + items) AS sharedDeviceIds,
                 reduce(acc = [], items IN collect(ipAddresses) |
                     acc + items) AS sharedIpAddresses

            ORDER BY neighbor.ApplicantID

            WITH root,
                 collect({
                     properties: properties(neighbor),
                     sharedDeviceIds: sharedDeviceIds,
                     sharedIpAddresses: sharedIpAddresses
                 })[0..25] AS neighbours

            RETURN properties(root) AS rootProperties,
                   neighbours
            """;

    private final Neo4jClient neo4jClient;

    public GraphRepository(Neo4jClient neo4jClient) {
        this.neo4jClient = neo4jClient;
    }

    public Optional<GraphApplicantProjection> findApplicantGraph(
            String externalApplicantId) {

        return neo4jClient.query(GRAPH_QUERY)
                .bind(externalApplicantId).to("externalId")
                .fetchAs(GraphApplicantProjection.class)
                .mappedBy((typeSystem, record) ->
                        new GraphApplicantProjection(
                                record.get("rootProperties").asMap(),
                                record.get("neighbours").asList(
                                        value -> value.asMap()
                                )
                        )
                )
                .one();
    }
}
