
package com.feat.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.github.javaparser.ParseProblemException;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.MemberValuePair;

import com.feat.dto.ApiEndpointResult;
import com.feat.dto.ClassDependencyResult;
import com.feat.dto.CodeAnalysisResponse;
import com.feat.entity.Project;
import com.feat.entity.ArchitectureClassNode;
import com.feat.repository.ProjectRepository;
import com.feat.repository.ArchitectureClassRepository;
import java.util.HashMap;
import java.util.Map;
@Service
public class JavaCodeAnalysisService {

    private final ProjectRepository projectRepository;
    private final ArchitectureClassRepository architectureClassRepository;

    public JavaCodeAnalysisService(
            ProjectRepository projectRepository,
            ArchitectureClassRepository architectureClassRepository) {

        this.projectRepository = projectRepository;
        this.architectureClassRepository = architectureClassRepository;
    }

    public CodeAnalysisResponse analyzeProject(Long projectId) {

        // Lists to store extracted information
        List<ApiEndpointResult> apiEndpoints = new ArrayList<>();
        List<ClassDependencyResult> classDependencies = new ArrayList<>();

        // List to store architecture nodes for Neo4j
        List<ArchitectureClassNode> architectureNodes = new ArrayList<>();
        List<DependencyLink> dependencyLinks = new ArrayList<>();
        // 1. Find project in database
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"));

        // 2. Check repository import status
        if (!"IMPORTED".equals(project.getStatus())
                || project.getLocalPath() == null
                || project.getLocalPath().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please import the repository first");
        }

        // 3. Get repository folder path
        Path repositoryPath = Paths.get(project.getLocalPath())
                .toAbsolutePath()
                .normalize();

        if (!Files.isDirectory(repositoryPath)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Imported repository folder not found");
        }

        // 4. Prepare analysis result lists
        List<CodeAnalysisResponse.JavaFileResult> fileResults =
                new ArrayList<>();

        List<String> failedFiles = new ArrayList<>();

        int totalFiles = 0;
        int totalClasses = 0;
        int totalInterfaces = 0;
        int totalMethods = 0;

        // 5. Find and analyse Java files
        try (Stream<Path> paths = Files.walk(repositoryPath)) {

            List<Path> javaFiles = paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> !isExcluded(
                            repositoryPath.relativize(path)))
                    .toList();

            totalFiles = javaFiles.size();

            for (Path javaFile : javaFiles) {

                try {

                    // Parse Java source code
                    CompilationUnit cu =
                            StaticJavaParser.parse(javaFile);

                    // Extract package name
                    String packageName =
                            cu.getPackageDeclaration()
                                    .map(p -> p.getNameAsString())
                                    .orElse("");

                    // Extract imports
                    List<String> imports = cu.getImports()
                            .stream()
                            .map(i -> i.getNameAsString()
                                    + (i.isAsterisk() ? ".*" : ""))
                            .toList();

                    List<CodeAnalysisResponse.TypeResult> types =
                            new ArrayList<>();

                    // 6. Extract classes and interfaces
                    for (ClassOrInterfaceDeclaration declaration :
                            cu.findAll(ClassOrInterfaceDeclaration.class)) {

                        // Extract class annotations
                        List<String> annotations =
                                declaration.getAnnotations()
                                        .stream()
                                        .map(a -> a.getNameAsString())
                                        .toList();

                        String type = declaration.isInterface()
                                ? "INTERFACE"
                                : "CLASS";

                        // Update class/interface counters
                        if (declaration.isInterface()) {
                            totalInterfaces++;
                        } else {
                            totalClasses++;
                        }

                        // Current class name
                        String className =
                                declaration.getNameAsString();

                        // Current source file
                        String sourceFile =
                                repositoryPath.relativize(javaFile)
                                        .toString();

                        // 7. Extract field dependencies
                        for (var field : declaration.getFields()) {

                            for (var variable : field.getVariables()) {

                                String targetType =
                                        variable.getTypeAsString();

                                if (shouldRecordDependency(targetType)) {

                                    classDependencies.add(
                                            new ClassDependencyResult(
                                                    className,
                                                    targetType,
                                                    "FIELD",
                                                    sourceFile
                                            )
                                    );
                                    dependencyLinks.add(
                                            new DependencyLink(
                                                    projectId + ":" + sourceFile + ":" + className,
                                                    targetType
                                            )
                                    );
                                }
                            }
                        }

                        // 8. Extract constructor dependencies
                        for (var constructor :
                                declaration.getConstructors()) {

                            for (var parameter :
                                    constructor.getParameters()) {

                                String targetType =
                                        parameter.getTypeAsString();

                                if (shouldRecordDependency(targetType)) {

                                    classDependencies.add(
                                            new ClassDependencyResult(
                                                    className,
                                                    targetType,
                                                    "CONSTRUCTOR_PARAMETER",
                                                    sourceFile
                                            )
                                    );
                                    dependencyLinks.add(
                                            new DependencyLink(
                                                    projectId + ":" + sourceFile + ":" + className,
                                                    targetType
                                            )
                                    );
                                }
                            }
                        }

                        // 9. Extract class-level API path
                        String classPath =
                                getAnnotationPath(
                                        declaration.getAnnotations(),
                                        "RequestMapping"
                                );

                        // List to store methods
                        List<CodeAnalysisResponse.MethodResult> methods =
                                new ArrayList<>();

                        // 10. Extract methods
                        for (MethodDeclaration method :
                                declaration.getMethods()) {

                            // Extract method annotations
                            List<String> methodAnnotations =
                                    method.getAnnotations()
                                            .stream()
                                            .map(a -> a.getNameAsString())
                                            .toList();

                            // Store method information
                            methods.add(
                                    new CodeAnalysisResponse.MethodResult(
                                            method.getNameAsString(),
                                            method.getTypeAsString(),
                                            method.getParameters().size(),
                                            methodAnnotations
                                    )
                            );

                            totalMethods++;

                            // 11. Extract REST API endpoints
                            for (AnnotationExpr annotation :
                                    method.getAnnotations()) {

                                String annotationName =
                                        annotation.getNameAsString();

                                String httpMethod =
                                        switch (annotationName) {
                                            case "GetMapping" -> "GET";
                                            case "PostMapping" -> "POST";
                                            case "PutMapping" -> "PUT";
                                            case "DeleteMapping" -> "DELETE";
                                            case "PatchMapping" -> "PATCH";
                                            default -> null;
                                        };

                                if (httpMethod != null) {

                                    String methodPath =
                                            getAnnotationPath(
                                                    List.of(annotation),
                                                    annotationName
                                            );

                                    String endpoint =
                                            combinePaths(
                                                    classPath,
                                                    methodPath
                                            );

                                    apiEndpoints.add(
                                            new ApiEndpointResult(
                                                    className,
                                                    method.getNameAsString(),
                                                    httpMethod,
                                                    endpoint
                                            )
                                    );
                                }
                            }
                        }

                        // 12. Store class information in analysis result
                        types.add(
                                new CodeAnalysisResponse.TypeResult(
                                        className,
                                        type,
                                        annotations,
                                        methods
                                )
                        );

                        // 13. Prepare Neo4j architecture node
                        String nodeId = projectId
                                + ":" + sourceFile
                                + ":" + className;

                        ArchitectureClassNode architectureNode =
                                new ArchitectureClassNode(
                                        nodeId,
                                        projectId,
                                        className,
                                        packageName,
                                        type,
                                        sourceFile
                                );

                        architectureNodes.add(architectureNode);
                    }

                    // 14. Store file information
                    String relativePath =
                            repositoryPath.relativize(javaFile)
                                    .toString();

                    fileResults.add(
                            new CodeAnalysisResponse.JavaFileResult(
                                    relativePath,
                                    packageName,
                                    imports,
                                    types
                            )
                    );

                } catch (IOException | ParseProblemException e) {

                    // Record files that could not be parsed
                    failedFiles.add(
                            repositoryPath.relativize(javaFile)
                                    .toString()
                    );
                }
            }

        } catch (IOException e) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to scan repository files",
                    e
            );
        }

        // 15. Automatically save extracted classes and interfaces in Neo4j
        if (!architectureNodes.isEmpty()) {

            // First save all class nodes
            architectureClassRepository.saveAll(architectureNodes);

            // Build a lookup of class names and their Neo4j nodes
            Map<String, List<ArchitectureClassNode>> nodesByName =
                    new HashMap<>();

            for (ArchitectureClassNode node : architectureNodes) {

                nodesByName.computeIfAbsent(
                        node.getClassName(),
                        key -> new ArrayList<>()
                ).add(node);
            }

            // Create relationships using extracted dependencies
            for (DependencyLink link : dependencyLinks) {

                List<String> targetNames =
                        extractCandidateClassNames(link.targetType());

                for (String targetName : targetNames) {

                    List<ArchitectureClassNode> targets =
                            nodesByName.get(targetName);

                    if (targets == null) {
                        continue;
                    }

                    for (ArchitectureClassNode target : targets) {

                        if (!link.sourceId().equals(target.getId())) {

                            architectureClassRepository.createDependency(
                                    link.sourceId(),
                                    target.getId()
                            );
                        }
                    }
                }
            }
        }

        // 16. Return complete analysis report
        return new CodeAnalysisResponse(
                project.getId(),
                project.getProjectName(),
                totalFiles,
                totalClasses,
                totalInterfaces,
                totalMethods,
                fileResults.size(),
                failedFiles.size(),
                fileResults,
                failedFiles,
                apiEndpoints,
                classDependencies
        );
    }

    // Extract annotation path
    private String getAnnotationPath(
            List<AnnotationExpr> annotations,
            String annotationName) {

        for (AnnotationExpr annotation : annotations) {

            if (!annotation.getNameAsString()
                    .equals(annotationName)) {

                continue;
            }

            // Example: @RequestMapping("/orders")
            if (annotation.isSingleMemberAnnotationExpr()) {

                return getStringValue(
                        annotation.asSingleMemberAnnotationExpr()
                                .getMemberValue()
                );
            }

            // Example: @RequestMapping(value="/orders")
            // Example: @GetMapping(path="/orders")
            if (annotation.isNormalAnnotationExpr()) {

                for (MemberValuePair pair :
                        annotation.asNormalAnnotationExpr()
                                .getPairs()) {

                    if (pair.getNameAsString().equals("value")
                            || pair.getNameAsString().equals("path")) {

                        return getStringValue(pair.getValue());
                    }
                }
            }
        }

        return "";
    }

    // Extract string value from annotation
    private String getStringValue(
            com.github.javaparser.ast.expr.Expression expression) {

        // Single string
        if (expression.isStringLiteralExpr()) {

            return expression.asStringLiteralExpr().asString();
        }

        // Array of strings
        if (expression.isArrayInitializerExpr()) {

            return expression.asArrayInitializerExpr()
                    .getValues()
                    .stream()
                    .filter(v -> v.isStringLiteralExpr())
                    .map(v -> v.asStringLiteralExpr().asString())
                    .findFirst()
                    .orElse("");
        }

        return "";
    }

    // Combine class path and method path
    private String combinePaths(
            String classPath,
            String methodPath) {

        String first = classPath == null ? "" : classPath;
        String second = methodPath == null ? "" : methodPath;

        String result = (first + "/" + second)
                .replaceAll("/+", "/");

        if (result.isEmpty()) {
            return "/";
        }

        return result.startsWith("/")
                ? result
                : "/" + result;
    }

    // Ignore unnecessary directories
    private boolean isExcluded(Path relativePath) {

        for (Path part : relativePath) {

            String folder = part.toString();

            if (folder.equals(".git")
                    || folder.equals("target")
                    || folder.equals("build")
                    || folder.equals("node_modules")) {

                return true;
            }
        }

        return false;
    }

    // Filter primitive and common Java types
    private boolean shouldRecordDependency(String type) {

        return !type.equals("String")
                && !type.equals("int")
                && !type.equals("long")
                && !type.equals("double")
                && !type.equals("float")
                && !type.equals("boolean")
                && !type.equals("byte")
                && !type.equals("short")
                && !type.equals("char")
                && !type.equals("Integer")
                && !type.equals("Long")
                && !type.equals("Double")
                && !type.equals("Float")
                && !type.equals("Boolean")
                && !type.equals("Character");
    }
 // Extract application class names from dependency types
    private List<String> extractCandidateClassNames(String type) {

        List<String> result = new ArrayList<>();

        if (type == null || type.isBlank()) {
            return result;
        }

        String cleaned = type
                .replace("[]", "")
                .replace("...", "")
                .replace("? extends ", "")
                .replace("? super ", "")
                .replace("?", "");

        // Extract generic types, e.g. List<OrderService>
        int start = cleaned.indexOf('<');
        int end = cleaned.lastIndexOf('>');

        if (start >= 0 && end > start) {
            cleaned = cleaned.substring(start + 1, end);
        }

        String[] parts = cleaned.split("[,<>\\s&]+");

        for (String part : parts) {

            if (part.isBlank()
                    || part.equals("extends")
                    || part.equals("super")) {
                continue;
            }

            // Convert fully qualified names to simple class names
            String simpleName = part.substring(
                    part.lastIndexOf('.') + 1
            );

            if (!simpleName.isBlank()
                    && !result.contains(simpleName)) {
                result.add(simpleName);
            }
        }

        return result;
    }

    // Stores a source node ID and its dependency type
    private record DependencyLink(
            String sourceId,
            String targetType) {
    }
}
