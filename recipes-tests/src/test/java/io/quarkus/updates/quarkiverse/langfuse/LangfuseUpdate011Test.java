package io.quarkus.updates.quarkiverse.langfuse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.openrewrite.gradle.Assertions.buildGradle;
import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.java.Assertions.mavenProject;
import static org.openrewrite.java.Assertions.srcMainJava;
import static org.openrewrite.maven.Assertions.pomXml;
import static org.openrewrite.properties.Assertions.properties;

import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.openrewrite.config.Environment;
import org.openrewrite.config.YamlResourceLoader;
import org.openrewrite.gradle.marker.GradleDependencyConfiguration;
import org.openrewrite.gradle.marker.GradleProject;
import org.openrewrite.java.JavaParser;
import org.openrewrite.maven.tree.Dependency;
import org.openrewrite.maven.tree.GroupArtifactVersion;
import org.openrewrite.maven.tree.MavenRepository;
import org.openrewrite.maven.tree.ResolvedDependency;
import org.openrewrite.maven.tree.ResolvedGroupArtifactVersion;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;
import org.openrewrite.test.TypeValidation;

/**
 * Proves the wiring only: the recipe file calls
 * {@code io.quarkiverse.aitelemetry.migration.MigrateFromQuarkusLangfuse} from the
 * {@code quarkus-ai-telemetry-migration} dependency. The recipe's own cases are tested in
 * https://github.com/quarkiverse/quarkus-ai-telemetry (migration module).
 */
public class LangfuseUpdate011Test implements RewriteTest {

    private static final String RECIPE_FILE = "/quarkus-updates/io.quarkiverse.langfuse/quarkus-langfuse/0.11.0.yaml";
    private static final String RECIPE = "io.quarkus.updates.langfuse.langfuse011.MigrateToQuarkusAiTelemetry";

    @Override
    public void defaults(RecipeSpec spec) {
        // The recipe file only refers to a recipe that lives in the quarkus-ai-telemetry-migration jar, so the classpath has
        // to be scanned too (same as CamelQuarkusTestUtil). CoreTestUtil.recipe() loads the file alone and fails validation
        spec.recipe(Environment.builder()
                        .scanYamlResources()
                        .load(new YamlResourceLoader(
                                getClass().getResourceAsStream(RECIPE_FILE), URI.create("rewrite.yml"), new Properties()))
                        .build()
                        .activateRecipes(RECIPE))
                .parser(JavaParser.fromJavaVersion().logCompilationWarningsAndErrors(true))
                .typeValidationOptions(TypeValidation.none());
    }

    @Test
    void mavenDependencyIsMovedAndGetsTheBom() {
        rewriteRun(
                //language=xml
                pomXml(
                        """
                                <project>
                                  <modelVersion>4.0.0</modelVersion>
                                  <groupId>org.acme</groupId>
                                  <artifactId>app</artifactId>
                                  <version>1.0.0-SNAPSHOT</version>
                                  <properties>
                                    <langfuse.version>0.10.0</langfuse.version>
                                  </properties>
                                  <dependencies>
                                    <dependency>
                                      <groupId>io.quarkiverse.langfuse</groupId>
                                      <artifactId>quarkus-langfuse</artifactId>
                                      <version>${langfuse.version}</version>
                                    </dependency>
                                  </dependencies>
                                </project>
                                """,
                        spec -> spec.after(pom -> {
                            assertThat(pom)
                                    .contains("<artifactId>quarkus-ai-telemetry-langfuse</artifactId>")
                                    .contains("<artifactId>quarkus-ai-telemetry-bom</artifactId>")
                                    .doesNotContain("io.quarkiverse.langfuse")
                                    .doesNotContain("langfuse.version")
                                    .doesNotContainPattern("quarkus-ai-telemetry-langfuse</artifactId>\\s*<version>");
                            return pom;
                        })));
    }

    @Test
    void configKeyAndJavaImportAreMigrated() {
        rewriteRun(
                //language=properties
                properties(
                        "quarkus.langfuse.base-url=http://localhost:3000\n",
                        "quarkus.ai-telemetry.langfuse.base-url=http://localhost:3000\n",
                        spec -> spec.path("src/main/resources/application.properties")),
                //language=java
                java(
                        """
                                package org.acme;

                                import io.quarkiverse.langfuse.QuarkusLangfuseClient;

                                class App {
                                    QuarkusLangfuseClient client;
                                }
                                """,
                        """
                                package org.acme;

                                import io.quarkiverse.aitelemetry.langfuse.QuarkusLangfuseClient;

                                class App {
                                    QuarkusLangfuseClient client;
                                }
                                """,
                        spec -> spec.path("src/main/java/org/acme/App.java")));
    }

    @Test
    void gradleDependencyIsMovedAndGetsTheBom() {
        // No Gradle tooling API in this module, so the GradleProject marker is built by hand like CoreUpdate339Test does.
        // The Gradle recipes in the migration jar only act on a build file whose marker lists the dependency as resolved
        // (their FindDependency precondition reads the resolved dependencies), hence the ResolvedDependency
        Dependency dep = Dependency.builder()
                .gav(new GroupArtifactVersion("io.quarkiverse.langfuse", "quarkus-langfuse", "0.10.0"))
                .build();
        ResolvedDependency resolved = ResolvedDependency.builder()
                .gav(new ResolvedGroupArtifactVersion(null, "io.quarkiverse.langfuse", "quarkus-langfuse", "0.10.0", null))
                .requested(dep)
                .depth(0)
                .build();
        // Like a real project: "implementation" only declares, the resolvable "compileClasspath" extends it and holds the resolved tree
        GradleDependencyConfiguration implementation = new GradleDependencyConfiguration("implementation", null, true, false, true,
                true, Collections.emptyList(), List.of(dep), Collections.emptyList(), null, null, null, null);
        GradleDependencyConfiguration compileClasspath = new GradleDependencyConfiguration("compileClasspath", null, true, true,
                false, false, List.of(implementation), Collections.emptyList(), List.of(resolved), null, null, null, null);
        GradleProject gradleProject = GradleProject.builder()
                .group("org.acme")
                .name("app")
                .version("1.0-SNAPSHOT")
                .nameToConfiguration(Map.of("implementation", implementation, "compileClasspath", compileClasspath))
                .mavenRepositories(List.of(MavenRepository.MAVEN_LOCAL_DEFAULT, MavenRepository.MAVEN_CENTRAL))
                .build();
        rewriteRun(
                // AddGradleBom only adds the BOM to a project that has a Java source set, so the build file needs a source next to it
                mavenProject("app",
                //language=properties
                properties(
                        """
                                quarkusPlatformVersion=4.0.1
                                langfuseVersion=0.10.0
                                """,
                        """
                                quarkusPlatformVersion=4.0.1
                                """,
                        spec -> spec.path("gradle.properties")),
                srcMainJava(java("package org.acme; class App {}")),
                buildGradle(
                        """
                                plugins {
                                    id 'java'
                                }
                                repositories {
                                    mavenCentral()
                                }
                                dependencies {
                                    implementation enforcedPlatform("io.quarkus.platform:quarkus-bom:${quarkusPlatformVersion}")
                                    implementation "io.quarkiverse.langfuse:quarkus-langfuse:${langfuseVersion}"
                                }
                                """,
                        spec -> spec.after(build -> {
                            assertThat(build)
                                    .contains("\"io.quarkiverse.aitelemetry:quarkus-ai-telemetry-langfuse\"")
                                    .contains("platform(\"io.quarkiverse.aitelemetry:quarkus-ai-telemetry-bom:")
                                    .doesNotContain("io.quarkiverse.langfuse");
                            return build;
                        }).markers(gradleProject))));
    }
}
