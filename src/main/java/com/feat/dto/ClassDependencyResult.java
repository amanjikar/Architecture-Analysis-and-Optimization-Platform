package com.feat.dto;

public record ClassDependencyResult(
    String sourceClass,
    String targetType,
    String dependencyType,
    String sourceFile
) {}