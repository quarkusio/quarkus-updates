package io.quarkus.updates.core;

import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.maven.Assertions.pomXml;
import static org.openrewrite.properties.Assertions.properties;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

public class CoreUpdate401Test implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        CoreTestUtil.recipe(spec, Path.of("quarkus-updates", "core", "4.0.1.yaml"))
                .parser(JavaParser.fromJavaVersion().dependsOn(
                        """
                        package jakarta.enterprise.inject;
                        public @interface Any {}
                        """,
                        """
                        package jakarta.inject;
                        public @interface Inject {}
                        """,
                        """
                        package io.smallrye.reactive.messaging.memory;
                        public interface InMemorySource<T> {
                            void send(T payload);
                        }
                        """,
                        """
                        package io.smallrye.reactive.messaging.memory;
                        public class InMemoryConnector {
                            public <T> InMemorySource<T> source(String channel) { return null; }
                        }
                        """));
    }

    @Test
    void testSpringTestDependencyRename() {
        //language=xml
        rewriteRun(pomXml("""
            <project>
                <modelVersion>4.0.0</modelVersion>
                <groupId>org.acme</groupId>
                <artifactId>my-app</artifactId>
                <version>1.0-SNAPSHOT</version>
                <dependencies>
                    <dependency>
                        <groupId>io.quarkus</groupId>
                        <artifactId>quarkus-test-spring</artifactId>
                        <version>4.0.1</version>
                        <scope>test</scope>
                    </dependency>
                </dependencies>
            </project>
            """,
            """
            <project>
                <modelVersion>4.0.0</modelVersion>
                <groupId>org.acme</groupId>
                <artifactId>my-app</artifactId>
                <version>1.0-SNAPSHOT</version>
                <dependencies>
                    <dependency>
                        <groupId>io.quarkus</groupId>
                        <artifactId>quarkus-spring-test</artifactId>
                        <version>4.0.1</version>
                        <scope>test</scope>
                    </dependency>
                </dependencies>
            </project>
            """));
    }

    @Test
    void testSmallRyeTestingConnectorDependency() {
        //language=xml
        rewriteRun(pomXml("""
            <project>
                <modelVersion>4.0.0</modelVersion>
                <groupId>org.acme</groupId>
                <artifactId>my-app</artifactId>
                <version>1.0-SNAPSHOT</version>
                <dependencies>
                    <dependency>
                        <groupId>io.smallrye.reactive</groupId>
                        <artifactId>smallrye-reactive-messaging-in-memory</artifactId>
                        <version>5.0.0</version>
                        <scope>test</scope>
                    </dependency>
                </dependencies>
            </project>
            """,
            """
            <project>
                <modelVersion>4.0.0</modelVersion>
                <groupId>org.acme</groupId>
                <artifactId>my-app</artifactId>
                <version>1.0-SNAPSHOT</version>
                <dependencies>
                    <dependency>
                        <groupId>io.smallrye.reactive</groupId>
                        <artifactId>smallrye-reactive-messaging-testing</artifactId>
                        <version>5.0.0</version>
                        <scope>test</scope>
                    </dependency>
                </dependencies>
            </project>
            """));
    }

    @Test
    void testSmallRyeTestingConnectorProperties() {
        //language=properties
        rewriteRun(properties(
            """
            mp.messaging.incoming.fights.connector=smallrye-kafka
            %test.mp.messaging.incoming.fights.connector=smallrye-in-memory
            %test.mp.messaging.outgoing.results.connector=smallrye-in-memory
            %test.mp.messaging.outgoing.other.connector=smallrye-kafka
            """,
            """
            mp.messaging.incoming.fights.connector=smallrye-kafka
            %test.mp.messaging.incoming.fights.connector=smallrye-testing
            %test.mp.messaging.outgoing.results.connector=smallrye-testing
            %test.mp.messaging.outgoing.other.connector=smallrye-kafka
            """,
            spec -> spec.path("src/main/resources/application.properties")));
    }

    @Test
    void testSmallRyeTestingConnectorJava() {
        //language=java
        rewriteRun(java(
            """
            package org.acme;

            import jakarta.enterprise.inject.Any;
            import jakarta.inject.Inject;

            import io.smallrye.reactive.messaging.memory.InMemoryConnector;

            class FightsTests {
                @Inject
                @Any
                InMemoryConnector connector;

                void test() {
                    connector.source("fights").send("fight");
                }
            }
            """,
            """
            package org.acme;

            import io.smallrye.reactive.messaging.memory.TestingConnector;
            import jakarta.inject.Inject;
            import org.eclipse.microprofile.reactive.messaging.spi.Connector;

            class FightsTests {
                @Inject
                @Connector("smallrye-testing")
                TestingConnector connector;

                void test() {
                    connector.source("fights").deliver("fight");
                }
            }
            """));
    }
}
