
package com.feat.config;

import org.neo4j.driver.Driver;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.data.neo4j.core.DatabaseSelectionProvider;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.data.neo4j.core.Neo4jTemplate;
import org.springframework.data.neo4j.core.mapping.Neo4jMappingContext;
import org.springframework.data.neo4j.core.transaction.Neo4jTransactionManager;

@Configuration(proxyBeanMethods = false)
public class Neo4jConfig {

    @Bean
    public Neo4jTemplate neo4jTemplate(
            Neo4jClient neo4jClient,
            Neo4jMappingContext neo4jMappingContext,
            Driver driver,
            DatabaseSelectionProvider databaseSelectionProvider) {

        Neo4jTransactionManager transactionManager =
                new Neo4jTransactionManager(
                        driver,
                        databaseSelectionProvider
                );

        return new Neo4jTemplate(
                neo4jClient,
                neo4jMappingContext,
                transactionManager
        );
    }
}
