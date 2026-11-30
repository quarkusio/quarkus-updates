package io.quarkus.updates.quarkiverse.wiremock;

import static org.openrewrite.maven.Assertions.pomXml;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import io.quarkus.updates.core.CoreTestUtil;

public class WireMockTestUpdate40Test implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        CoreTestUtil.recipe(spec, Path.of("quarkus-updates", "io.quarkiverse.wiremock", "quarkus-wiremock-test", "4.0.yaml"));
    }

    @Test
    void testInlineVersion() {
        //language=xml
        rewriteRun(pomXml("""
            <project>
                <modelVersion>4.0.0</modelVersion>
                <groupId>org.acme</groupId>
                <artifactId>my-app</artifactId>
                <version>1.0-SNAPSHOT</version>
                <dependencies>
                    <dependency>
                        <groupId>io.quarkiverse.wiremock</groupId>
                        <artifactId>quarkus-wiremock-test</artifactId>
                        <version>1.8.1</version>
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
                        <groupId>io.quarkiverse.wiremock</groupId>
                        <artifactId>quarkus-wiremock-test</artifactId>
                        <version>2.0.0</version>
                        <scope>test</scope>
                    </dependency>
                </dependencies>
            </project>
            """));
    }

    @Test
    void testVersionProperty() {
        //language=xml
        rewriteRun(pomXml("""
            <project>
                <modelVersion>4.0.0</modelVersion>
                <groupId>org.acme</groupId>
                <artifactId>my-app</artifactId>
                <version>1.0-SNAPSHOT</version>
                <properties>
                    <wiremock.version>1.8.1</wiremock.version>
                </properties>
                <dependencies>
                    <dependency>
                        <groupId>io.quarkiverse.wiremock</groupId>
                        <artifactId>quarkus-wiremock-test</artifactId>
                        <version>${wiremock.version}</version>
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
                <properties>
                    <wiremock.version>2.0.0</wiremock.version>
                </properties>
                <dependencies>
                    <dependency>
                        <groupId>io.quarkiverse.wiremock</groupId>
                        <artifactId>quarkus-wiremock-test</artifactId>
                        <version>${wiremock.version}</version>
                        <scope>test</scope>
                    </dependency>
                </dependencies>
            </project>
            """));
    }

    @Test
    void testOtherDependencyNotChanged() {
        //language=xml
        rewriteRun(pomXml("""
            <project>
                <modelVersion>4.0.0</modelVersion>
                <groupId>org.acme</groupId>
                <artifactId>my-app</artifactId>
                <version>1.0-SNAPSHOT</version>
                <dependencies>
                    <dependency>
                        <groupId>io.quarkiverse.minio</groupId>
                        <artifactId>quarkus-minio</artifactId>
                        <version>3.9.3</version>
                    </dependency>
                </dependencies>
            </project>
            """));
    }
}
