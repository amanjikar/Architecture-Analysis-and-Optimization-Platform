
package com.feat.repository;

import java.util.List;

import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;

import com.feat.entity.ArchitectureClassNode;

public interface ArchitectureClassRepository
        extends Neo4jRepository<ArchitectureClassNode, String> {

    List<ArchitectureClassNode> findByProjectId(Long projectId);

    @Query("""
        MATCH (source:ArchitectureClass {id: $sourceId})
        MATCH (target:ArchitectureClass {id: $targetId})
        MERGE (source)-[:DEPENDS_ON]->(target)
        """)
    void createDependency(
            @Param("sourceId") String sourceId,
            @Param("targetId") String targetId);
}
