package com.feat.entity;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;

@Node("ArchitectureClass")
public class ArchitectureClassNode {

    @Id
    private String id;

    private Long projectId;
    private String className;
    private String packageName;
    private String classType;
    private String sourceFile;

    public ArchitectureClassNode() {
    }

    public ArchitectureClassNode(
            String id,
            Long projectId,
            String className,
            String packageName,
            String classType,
            String sourceFile) {

        this.id = id;
        this.projectId = projectId;
        this.className = className;
        this.packageName = packageName;
        this.classType = classType;
        this.sourceFile = sourceFile;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getPackageName() {
        return packageName;
    }

    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    public String getClassType() {
        return classType;
    }

    public void setClassType(String classType) {
        this.classType = classType;
    }

    public String getSourceFile() {
        return sourceFile;
    }

    public void setSourceFile(String sourceFile) {
        this.sourceFile = sourceFile;
    }
}