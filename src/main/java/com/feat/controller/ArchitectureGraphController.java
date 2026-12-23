
package com.feat.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import com.feat.dto.ArchitectureGraphResponse;
import com.feat.entity.ArchitectureClassNode;
import com.feat.service.ArchitectureGraphService;

@RestController
@RequestMapping("/api/architecture")
@CrossOrigin(origins = "*")
public class ArchitectureGraphController {

    private final ArchitectureGraphService graphService;

    public ArchitectureGraphController(
            ArchitectureGraphService graphService) {

        this.graphService = graphService;
    }

    @PostMapping("/classes")
    public ArchitectureClassNode saveClass(
            @RequestBody ArchitectureClassNode node) {

        return graphService.saveClass(node);
    }

    @GetMapping("/classes")
    public List<ArchitectureClassNode> getAllClasses() {

        return graphService.getAllClasses();
    }

    @GetMapping("/projects/{projectId}/classes")
    public List<ArchitectureClassNode> getClassesByProject(
            @PathVariable Long projectId) {

        return graphService.getClassesByProject(projectId);
    }

    // New API: retrieve architecture graph
    @GetMapping("/projects/{projectId}/graph")
    public ArchitectureGraphResponse getArchitectureGraph(
            @PathVariable Long projectId) {

        return graphService.getArchitectureGraph(projectId);
    }
}
