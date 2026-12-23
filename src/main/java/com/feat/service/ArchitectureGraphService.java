
package com.feat.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;

import com.feat.dto.ArchitectureGraphResponse;
import com.feat.dto.ArchitectureGraphResponse.GraphEdge;
import com.feat.dto.ArchitectureGraphResponse.GraphNode;
import com.feat.entity.ArchitectureClassNode;
import com.feat.repository.ArchitectureClassRepository;

@Service
public class ArchitectureGraphService {

    private final ArchitectureClassRepository repository;
    private final Neo4jClient neo4jClient;

    public ArchitectureGraphService(
            ArchitectureClassRepository repository,
            Neo4jClient neo4jClient) {

        this.repository = repository;
        this.neo4jClient = neo4jClient;
    }

    public ArchitectureClassNode saveClass(
            ArchitectureClassNode node) {

        return repository.save(node);
    }

    public List<ArchitectureClassNode> getAllClasses() {

        return repository.findAll();
    }

    public List<ArchitectureClassNode> getClassesByProject(
            Long projectId) {

        return repository.findByProjectId(projectId);
    }

    // Retrieve complete architecture graph
    public ArchitectureGraphResponse getArchitectureGraph(
            Long projectId) {

        // 1. Retrieve all nodes belonging to the project
        Collection<Map<String, Object>> nodeRows =
                neo4jClient.query("""
                    MATCH (n:ArchitectureClass)
                    WHERE n.projectId = $projectId
                    RETURN n.id AS id,
                           n.className AS label,
                           n.packageName AS packageName,
                           n.classType AS classType,
                           n.sourceFile AS sourceFile
                    """)
                .bind(projectId)
                .to("projectId")
                .fetch()
                .all();

        List<GraphNode> nodes = new ArrayList<>();

        for (Map<String, Object> row : nodeRows) {

            nodes.add(new GraphNode(
                    getValue(row, "id"),
                    getValue(row, "label"),
                    getValue(row, "packageName"),
                    getValue(row, "classType"),
                    getValue(row, "sourceFile")
            ));
        }

        // 2. Retrieve relationships between project nodes
        Collection<Map<String, Object>> edgeRows =
                neo4jClient.query("""
                    MATCH (a:ArchitectureClass)
                          -[r:DEPENDS_ON]->
                          (b:ArchitectureClass)
                    WHERE a.projectId = $projectId
                      AND b.projectId = $projectId
                    RETURN elementId(r) AS id,
                           a.id AS source,
                           b.id AS target,
                           type(r) AS relationshipType
                    """)
                .bind(projectId)
                .to("projectId")
                .fetch()
                .all();

        List<GraphEdge> edges = new ArrayList<>();

        for (Map<String, Object> row : edgeRows) {

            edges.add(new GraphEdge(
                    getValue(row, "id"),
                    getValue(row, "source"),
                    getValue(row, "target"),
                    getValue(row, "relationshipType")
            ));
        }

        return new ArchitectureGraphResponse(nodes, edges);
    }

    // Safely convert database values to strings
    private String getValue(
            Map<String, Object> row,
            String key) {

        Object value = row.get(key);

        return value == null ? "" : value.toString();
    }
}
