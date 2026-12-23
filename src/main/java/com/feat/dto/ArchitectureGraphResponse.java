
package com.feat.dto;

import java.util.List;

public record ArchitectureGraphResponse(
        List<GraphNode> nodes,
        List<GraphEdge> edges
) {

    public record GraphNode(
            String id,
            String label,
            String packageName,
            String classType,
            String sourceFile
    ) {}

    public record GraphEdge(
            String id,
            String source,
            String target,
            String type
    ) {}
}
