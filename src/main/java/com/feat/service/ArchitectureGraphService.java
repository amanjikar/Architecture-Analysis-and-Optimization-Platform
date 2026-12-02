package com.feat.service;

import java.util.List;


import org.springframework.stereotype.Service;

import com.feat.entity.ArchitectureClassNode;
import com.feat.repository.ArchitectureClassRepository;

@Service
public class ArchitectureGraphService {
	

    private final ArchitectureClassRepository repository;

    public ArchitectureGraphService(ArchitectureClassRepository repository) {
        this.repository = repository;
    }

    // Save a Java class node in Neo4j
    public ArchitectureClassNode saveClass(ArchitectureClassNode node) {
        return repository.save(node);
    }

    // Get all Java class nodes
    public List<ArchitectureClassNode> getAllClasses() {
        return repository.findAll();
    }

    // Get Java classes belonging to a project
    public List<ArchitectureClassNode> getClassesByProject(Long projectId) {
        return repository.findByProjectId(projectId);
    }
}