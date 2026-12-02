package com.feat.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import com.feat.entity.ArchitectureClassNode;
import com.feat.service.ArchitectureGraphService;

@RestController
@RequestMapping("/api/architecture")
@CrossOrigin(origins = "*")
public class ArchitectureGraphController {

    private final ArchitectureGraphService graphService;

    public ArchitectureGraphController(ArchitectureGraphService graphService) {
        this.graphService = graphService;
    }

    // Save a class node
    @PostMapping("/classes")
    public ArchitectureClassNode saveClass(
            @RequestBody ArchitectureClassNode node) {
        return graphService.saveClass(node);
    }

    // Get all class nodes
    @GetMapping("/classes")
    public List<ArchitectureClassNode> getAllClasses() {
        return graphService.getAllClasses();
    }

    // Get classes by project ID
    @GetMapping("/projects/{projectId}/classes")
    public List<ArchitectureClassNode> getClassesByProject(
            @PathVariable Long projectId) {
        return graphService.getClassesByProject(projectId);
    }
}