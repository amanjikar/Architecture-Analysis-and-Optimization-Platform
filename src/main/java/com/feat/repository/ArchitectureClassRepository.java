package com.feat.repository;

import java.util.List;

import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.stereotype.Repository;

import com.feat.entity.ArchitectureClassNode;

@Repository
public interface ArchitectureClassRepository
        extends Neo4jRepository<ArchitectureClassNode, String> {

    List<ArchitectureClassNode> findByProjectId(Long projectId);

}