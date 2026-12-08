package io.quarkus.updates.core;

import static org.openrewrite.gradle.Assertions.buildGradle;
import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.maven.Assertions.pomXml;
import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

public class CoreUpdate41Test implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        CoreTestUtil.recipe(spec, Path.of("quarkus-updates", "core", "4.1.alpha1.yaml"))
                .parser(JavaParser.fromJavaVersion().dependsOn(
                        // legacy Undertow WebSockets
                        """
                        package io.quarkus.websockets;
                        public class BearerTokenClientEndpointConfigurator {
                            public BearerTokenClientEndpointConfigurator(String token) {}
                        }
                        """,
                        """
                        package io.quarkus.websockets.client.runtime;
                        public class WebSocketPrincipal {}
                        """,
                        """
                        package io.quarkus.websockets.client.deployment;
                        public class ServerWebSocketContainerBuildItem {}
                        """,
                        """
                        package io.quarkus.websockets.runtime;
                        public class WebsocketServerRecorder {}
                        """,
                        """
                        package io.quarkus.websockets.deployment;
                        public class ServerWebSocketProcessor {}
                        """,
                        // WebSockets Next, must never be touched
                        """
                        package io.quarkus.websockets.next;
                        public @interface WebSocket {
                            String path();
                        }
                        """,
                        """
                        package io.quarkus.websockets.next;
                        public @interface OnTextMessage {}
                        """,
                        """
                        package io.quarkus.websockets.next;
                        public interface WebSocketConnection {}
                        """,
                        """
                        package io.quarkus.websockets.next.runtime;
                        public class WebSocketConnectionImpl {}
                        """,
                        """
                        package io.quarkus.websockets.next.deployment;
                        public class WebSocketEndpointBuildItem {}
                        """));
    }

    @Test
    void testUndertowWebSocketsDependencies() {
        //language=xml
        rewriteRun(pomXml(
            """
            <project>
                <modelVersion>4.0.0</modelVersion>
                <groupId>org.acme</groupId>
                <artifactId>my-app</artifactId>
                <version>1.0-SNAPSHOT</version>
                <dependencies>
                    <dependency>
                        <groupId>io.quarkus</groupId>
                        <artifactId>quarkus-websockets</artifactId>
                        <version>4.0.1</version>
                    </dependency>
                    <dependency>
                        <groupId>io.quarkus</groupId>
                        <artifactId>quarkus-websockets-client</artifactId>
                        <version>4.0.1</version>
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
                        <groupId>io.quarkiverse.undertow-websockets</groupId>
                        <artifactId>quarkus-undertow-websockets</artifactId>
                        <version>1.0.0</version>
                    </dependency>
                    <dependency>
                        <groupId>io.quarkiverse.undertow-websockets</groupId>
                        <artifactId>quarkus-undertow-websockets-client</artifactId>
                        <version>1.0.0</version>
                    </dependency>
                </dependencies>
            </project>
            """));
    }

    @Test
    void testUndertowWebSocketsDeploymentDependencies() {
        //language=xml
        rewriteRun(pomXml(
            """
            <project>
                <modelVersion>4.0.0</modelVersion>
                <groupId>org.acme</groupId>
                <artifactId>my-extension-deployment</artifactId>
                <version>1.0-SNAPSHOT</version>
                <dependencies>
                    <dependency>
                        <groupId>io.quarkus</groupId>
                        <artifactId>quarkus-websockets-deployment</artifactId>
                        <version>4.0.1</version>
                    </dependency>
                    <dependency>
                        <groupId>io.quarkus</groupId>
                        <artifactId>quarkus-websockets-client-deployment</artifactId>
                        <version>4.0.1</version>
                    </dependency>
                </dependencies>
            </project>
            """,
            """
            <project>
                <modelVersion>4.0.0</modelVersion>
                <groupId>org.acme</groupId>
                <artifactId>my-extension-deployment</artifactId>
                <version>1.0-SNAPSHOT</version>
                <dependencies>
                    <dependency>
                        <groupId>io.quarkiverse.undertow-websockets</groupId>
                        <artifactId>quarkus-undertow-websockets-deployment</artifactId>
                        <version>1.0.0</version>
                    </dependency>
                    <dependency>
                        <groupId>io.quarkiverse.undertow-websockets</groupId>
                        <artifactId>quarkus-undertow-websockets-client-deployment</artifactId>
                        <version>1.0.0</version>
                    </dependency>
                </dependencies>
            </project>
            """));
    }

    /**
     * The usual case: the version is managed by the Quarkus BOM. As the Quarkiverse extension is not managed, an
     * explicit version must be added. The WebSockets Next dependency sitting next to it must be left alone.
     */
    @Test
    void testUndertowWebSocketsManagedDependency() {
        //language=xml
        rewriteRun(pomXml(
            """
            <project>
                <modelVersion>4.0.0</modelVersion>
                <groupId>org.acme</groupId>
                <artifactId>my-app</artifactId>
                <version>1.0-SNAPSHOT</version>
                <dependencyManagement>
                    <dependencies>
                        <dependency>
                            <groupId>io.quarkus</groupId>
                            <artifactId>quarkus-bom</artifactId>
                            <version>4.0.1</version>
                            <type>pom</type>
                            <scope>import</scope>
                        </dependency>
                    </dependencies>
                </dependencyManagement>
                <dependencies>
                    <dependency>
                        <groupId>io.quarkus</groupId>
                        <artifactId>quarkus-websockets</artifactId>
                    </dependency>
                    <dependency>
                        <groupId>io.quarkus</groupId>
                        <artifactId>quarkus-websockets-next</artifactId>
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
                <dependencyManagement>
                    <dependencies>
                        <dependency>
                            <groupId>io.quarkus</groupId>
                            <artifactId>quarkus-bom</artifactId>
                            <version>4.0.1</version>
                            <type>pom</type>
                            <scope>import</scope>
                        </dependency>
                    </dependencies>
                </dependencyManagement>
                <dependencies>
                    <dependency>
                        <groupId>io.quarkiverse.undertow-websockets</groupId>
                        <artifactId>quarkus-undertow-websockets</artifactId>
                        <version>1.0.0</version>
                    </dependency>
                    <dependency>
                        <groupId>io.quarkus</groupId>
                        <artifactId>quarkus-websockets-next</artifactId>
                    </dependency>
                </dependencies>
            </project>
            """));
    }

    @Test
    void testWebSocketsNextDependenciesNotChanged() {
        //language=xml
        rewriteRun(pomXml(
            """
            <project>
                <modelVersion>4.0.0</modelVersion>
                <groupId>org.acme</groupId>
                <artifactId>my-app</artifactId>
                <version>1.0-SNAPSHOT</version>
                <dependencies>
                    <dependency>
                        <groupId>io.quarkus</groupId>
                        <artifactId>quarkus-websockets-next</artifactId>
                        <version>4.0.1</version>
                    </dependency>
                    <dependency>
                        <groupId>io.quarkus</groupId>
                        <artifactId>quarkus-websockets-next-deployment</artifactId>
                        <version>4.0.1</version>
                    </dependency>
                    <dependency>
                        <groupId>io.quarkus</groupId>
                        <artifactId>quarkus-websockets-next-spi</artifactId>
                        <version>4.0.1</version>
                    </dependency>
                </dependencies>
            </project>
            """));
    }

    @Test
    void testUndertowWebSocketsGradleDependencies() {
        // the Gradle recipes need the project model the Gradle plugin provides at update time
        org.openrewrite.maven.tree.Dependency websockets = org.openrewrite.maven.tree.Dependency.builder()
                .gav(new org.openrewrite.maven.tree.GroupArtifactVersion("io.quarkus", "quarkus-websockets", null))
                .build();
        org.openrewrite.maven.tree.Dependency websocketsNext = org.openrewrite.maven.tree.Dependency.builder()
                .gav(new org.openrewrite.maven.tree.GroupArtifactVersion("io.quarkus", "quarkus-websockets-next", null))
                .build();
        org.openrewrite.gradle.marker.GradleDependencyConfiguration implementation =
                new org.openrewrite.gradle.marker.GradleDependencyConfiguration("implementation", null, true, true, true, true,
                        java.util.Collections.emptyList(), java.util.List.of(websockets, websocketsNext),
                        java.util.Collections.emptyList(), null, null, null, null);
        org.openrewrite.gradle.marker.GradleProject gradleProject = org.openrewrite.gradle.marker.GradleProject.builder()
                .group("org.acme")
                .name("my-app")
                .version("1.0-SNAPSHOT")
                .nameToConfiguration(java.util.Map.of("implementation", implementation))
                .build();
        //language=groovy
        rewriteRun(buildGradle(
            """
            plugins {
                id 'java'
            }

            dependencies {
                implementation enforcedPlatform('io.quarkus:quarkus-bom:4.0.1')
                implementation 'io.quarkus:quarkus-websockets'
                implementation 'io.quarkus:quarkus-websockets-next'
            }
            """,
            """
            plugins {
                id 'java'
            }

            dependencies {
                implementation enforcedPlatform('io.quarkus:quarkus-bom:4.0.1')
                implementation 'io.quarkiverse.undertow-websockets:quarkus-undertow-websockets:1.0.0'
                implementation 'io.quarkus:quarkus-websockets-next'
            }
            """,
            spec -> spec.markers(gradleProject)));
    }

    @Test
    void testUndertowWebSocketsTypes() {
        //language=java
        rewriteRun(java(
            """
            package org.acme;

            import io.quarkus.websockets.BearerTokenClientEndpointConfigurator;
            import io.quarkus.websockets.client.deployment.ServerWebSocketContainerBuildItem;
            import io.quarkus.websockets.client.runtime.WebSocketPrincipal;
            import io.quarkus.websockets.deployment.ServerWebSocketProcessor;
            import io.quarkus.websockets.runtime.WebsocketServerRecorder;

            class MyClient {
                BearerTokenClientEndpointConfigurator configurator = new BearerTokenClientEndpointConfigurator("token");
                WebSocketPrincipal principal;
                ServerWebSocketContainerBuildItem buildItem;
                ServerWebSocketProcessor processor;
                WebsocketServerRecorder recorder;
            }
            """,
            """
            package org.acme;

            import io.quarkiverse.undertow.websockets.BearerTokenClientEndpointConfigurator;
            import io.quarkiverse.undertow.websockets.client.deployment.ServerWebSocketContainerBuildItem;
            import io.quarkiverse.undertow.websockets.client.runtime.WebSocketPrincipal;
            import io.quarkiverse.undertow.websockets.deployment.ServerWebSocketProcessor;
            import io.quarkiverse.undertow.websockets.runtime.WebsocketServerRecorder;

            class MyClient {
                BearerTokenClientEndpointConfigurator configurator = new BearerTokenClientEndpointConfigurator("token");
                WebSocketPrincipal principal;
                ServerWebSocketContainerBuildItem buildItem;
                ServerWebSocketProcessor processor;
                WebsocketServerRecorder recorder;
            }
            """));
    }

    @Test
    void testWebSocketsNextTypesNotChanged() {
        //language=java
        rewriteRun(java(
            """
            package org.acme;

            import io.quarkus.websockets.next.OnTextMessage;
            import io.quarkus.websockets.next.WebSocket;
            import io.quarkus.websockets.next.WebSocketConnection;
            import io.quarkus.websockets.next.deployment.WebSocketEndpointBuildItem;
            import io.quarkus.websockets.next.runtime.WebSocketConnectionImpl;

            @WebSocket(path = "/chat")
            class Chat {
                WebSocketConnection connection;
                WebSocketConnectionImpl impl;
                WebSocketEndpointBuildItem buildItem;

                @OnTextMessage
                String onMessage(String message) {
                    return message;
                }
            }
            """));
    }

    @Test
    void testWebSocketsNextWildcardImportNotChanged() {
        //language=java
        rewriteRun(java(
            """
            package org.acme;

            import io.quarkus.websockets.next.*;

            @WebSocket(path = "/chat")
            class Chat {
                WebSocketConnection connection;
            }
            """));
    }

    /**
     * An application using both APIs: only the legacy import moves.
     */
    @Test
    void testMixedUsageOnlyChangesUndertowWebSockets() {
        //language=java
        rewriteRun(java(
            """
            package org.acme;

            import io.quarkus.websockets.BearerTokenClientEndpointConfigurator;
            import io.quarkus.websockets.next.WebSocket;
            import io.quarkus.websockets.next.WebSocketConnection;

            @WebSocket(path = "/chat")
            class Chat {
                WebSocketConnection connection;
                BearerTokenClientEndpointConfigurator configurator;
            }
            """,
            """
            package org.acme;

            import io.quarkiverse.undertow.websockets.BearerTokenClientEndpointConfigurator;
            import io.quarkus.websockets.next.WebSocket;
            import io.quarkus.websockets.next.WebSocketConnection;

            @WebSocket(path = "/chat")
            class Chat {
                WebSocketConnection connection;
                BearerTokenClientEndpointConfigurator configurator;
            }
            """));
    }

    /**
     * User code living in a package called io.quarkus.websockets (as some tests do) keeps its package.
     */
    @Test
    void testUserClassInLegacyRootPackageNotMoved() {
        //language=java
        rewriteRun(java(
            """
            package io.quarkus.websockets;

            import io.quarkus.websockets.next.WebSocket;

            @WebSocket(path = "/chat")
            class ChatServer {
            }
            """));
    }

    @Test
    void testUndertowWebSocketsProperties() {
        //language=properties
        rewriteRun(properties(
            """
            quarkus.websocket.max-frame-size=131072
            quarkus.websocket.dispatch-to-worker=true
            %dev.quarkus.websocket.dispatch-to-worker=false
            quarkus.websockets-next.server.max-frame-size=131072
            quarkus.websockets-next.server.auto-ping-interval=30S
            %dev.quarkus.websockets-next.server.max-message-size=1024
            """,
            """
            quarkus.undertow-websockets.max-frame-size=131072
            quarkus.undertow-websockets.dispatch-to-worker=true
            %dev.quarkus.undertow-websockets.dispatch-to-worker=false
            quarkus.websockets-next.server.max-frame-size=131072
            quarkus.websockets-next.server.auto-ping-interval=30S
            %dev.quarkus.websockets-next.server.max-message-size=1024
            """,
            spec -> spec.path("src/main/resources/application.properties")));
    }

    @Test
    void testWebSocketsNextPropertiesNotChanged() {
        //language=properties
        rewriteRun(properties(
            """
            quarkus.websockets-next.server.max-frame-size=131072
            quarkus.websockets-next.server.dispatch-to-worker=true
            quarkus.websockets-next.client.max-frame-size=131072
            %test.quarkus.websockets-next.server.supported-subprotocols=v1
            """,
            spec -> spec.path("src/main/resources/application.properties")));
    }

    @Test
    void testUndertowWebSocketsYaml() {
        //language=yaml
        rewriteRun(yaml(
            """
            quarkus:
              websocket:
                max-frame-size: 131072
                dispatch-to-worker: true
              websockets-next:
                server:
                  max-frame-size: 131072
            """,
            """
            quarkus:
              websockets-next:
                server:
                  max-frame-size: 131072
              undertow-websockets:
                max-frame-size: 131072
                dispatch-to-worker: true
            """,
            spec -> spec.path("src/main/resources/application.yaml")));
    }

    @Test
    void testWebSocketsNextYamlNotChanged() {
        //language=yaml
        rewriteRun(yaml(
            """
            quarkus:
              websockets-next:
                server:
                  max-frame-size: 131072
                  dispatch-to-worker: true
            """,
            spec -> spec.path("src/main/resources/application.yaml")));
    }
}
