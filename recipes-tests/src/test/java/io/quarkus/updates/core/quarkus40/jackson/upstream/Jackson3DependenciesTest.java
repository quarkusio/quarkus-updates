/*
 * Copyright 2025 the original author or authors.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * <p>
 * https://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.quarkus.updates.core.quarkus40.jackson.upstream;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openrewrite.DocumentExample;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.Issue;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.openrewrite.gradle.Assertions.buildGradle;
import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.java.Assertions.mavenProject;
import static org.openrewrite.java.Assertions.srcMainJava;
import static org.openrewrite.maven.Assertions.pomXml;

class Jackson3DependenciesTest implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.quarkus.updates.core.quarkus40.jackson.upstream.UpgradeJackson_2_3");
    }

    @DocumentExample
    @Test
    void jacksonAnnotations() {
        rewriteRun(
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <dependencies>
                      <dependency>
                          <groupId>com.fasterxml.jackson.core</groupId>
                          <artifactId>jackson-annotations</artifactId>
                          <version>2.19.0</version>
                      </dependency>
                  </dependencies>
              </project>
              """,
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <dependencies>
                      <dependency>
                          <groupId>com.fasterxml.jackson.core</groupId>
                          <artifactId>jackson-annotations</artifactId>
                          <version>2.22</version>
                      </dependency>
                  </dependencies>
              </project>
              """
          )
        );
    }

    @Issue("https://github.com/moderneinc/customer-requests/issues/2360")
    @Test
    void jacksonAnnotationsWithSharedVersionProperty() {
        rewriteRun(
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <properties>
                      <jackson.version>2.19.0</jackson.version>
                  </properties>
                  <dependencies>
                      <dependency>
                          <groupId>com.fasterxml.jackson.core</groupId>
                          <artifactId>jackson-annotations</artifactId>
                          <version>${jackson.version}</version>
                      </dependency>
                      <dependency>
                          <groupId>com.fasterxml.jackson.core</groupId>
                          <artifactId>jackson-databind</artifactId>
                          <version>${jackson.version}</version>
                      </dependency>
                  </dependencies>
              </project>
              """,
            spec -> spec.after(pom ->
              assertThat(pom)
                .contains("<artifactId>jackson-annotations</artifactId>")
                .contains("<jackson.version>2.22</jackson.version>")
                .contains(">tools.jackson.core<")
                .contains(">jackson-databind<")
                .containsPattern("3\\.\\d+\\.\\d+")
                .actual())
          )
        );
    }

    @Test
    void sharedVersionPropertyStaysInTheModuleThatDeclaresIt() {
        rewriteRun(
          mavenProject("parent",
            pomXml(
              //language=xml
              """
                <project>
                    <modelVersion>4.0.0</modelVersion>
                    <groupId>org.example</groupId>
                    <artifactId>parent</artifactId>
                    <version>1.0.0</version>
                    <packaging>pom</packaging>
                    <properties>
                        <jackson.version>2.19.0</jackson.version>
                    </properties>
                    <modules>
                        <module>child</module>
                    </modules>
                    <dependencyManagement>
                        <dependencies>
                            <dependency>
                                <groupId>com.fasterxml.jackson.core</groupId>
                                <artifactId>jackson-annotations</artifactId>
                                <version>${jackson.version}</version>
                            </dependency>
                            <dependency>
                                <groupId>com.fasterxml.jackson.core</groupId>
                                <artifactId>jackson-core</artifactId>
                                <version>${jackson.version}</version>
                            </dependency>
                        </dependencies>
                    </dependencyManagement>
                </project>
                """,
              spec -> spec.after(pom ->
                assertThat(pom)
                  .contains("<jackson.version>2.22</jackson.version>")
                  .actual())
            ),
            mavenProject("child",
              pomXml(
                //language=xml
                """
                  <project>
                      <modelVersion>4.0.0</modelVersion>
                      <parent>
                          <groupId>org.example</groupId>
                          <artifactId>parent</artifactId>
                          <version>1.0.0</version>
                      </parent>
                      <artifactId>child</artifactId>
                      <dependencies>
                          <dependency>
                              <groupId>com.fasterxml.jackson.core</groupId>
                              <artifactId>jackson-annotations</artifactId>
                          </dependency>
                          <dependency>
                              <groupId>com.fasterxml.jackson.core</groupId>
                              <artifactId>jackson-core</artifactId>
                          </dependency>
                      </dependencies>
                  </project>
                  """,
                spec -> spec.after(pom ->
                  assertThat(pom)
                    .doesNotContain("<jackson.version>")
                    .doesNotContain("~~(") // Resolution failure markers
                    .contains(">tools.jackson.core<")
                    .actual())
              )
            )
          )
        );
    }

    @Test
    void lombokMinimumVersionBumped() {
        rewriteRun(
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <dependencies>
                      <dependency>
                          <groupId>org.projectlombok</groupId>
                          <artifactId>lombok</artifactId>
                          <version>1.18.40</version>
                          <scope>provided</scope>
                      </dependency>
                  </dependencies>
              </project>
              """,
            spec -> spec.after(pom ->
              assertThat(pom)
                .contains("<groupId>org.projectlombok</groupId>")
                .containsPattern("<version>1\\.18\\.(4[4-9]|[5-9]\\d|\\d{3,})")
                .actual())
          )
        );
    }

    @Test
    void jacksonCore() {
        rewriteRun(
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <dependencies>
                      <dependency>
                          <groupId>com.fasterxml.jackson.core</groupId>
                          <artifactId>jackson-core</artifactId>
                          <version>2.19.0</version>
                      </dependency>
                  </dependencies>
              </project>
              """,
            spec -> spec.after(pom ->
              assertThat(pom)
                .doesNotContain(">com.fasterxml.jackson.core<")
                .contains(">tools.jackson.core<")
                .containsPattern("3\\.\\d+\\.\\d+")
                .actual())
          )
        );
    }

    @Test
    void jacksonDatabind() {
        rewriteRun(
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <dependencies>
                      <dependency>
                          <groupId>com.fasterxml.jackson.core</groupId>
                          <artifactId>jackson-databind</artifactId>
                          <version>2.19.0</version>
                      </dependency>
                  </dependencies>
              </project>
              """,
            spec -> spec.after(pom ->
              assertThat(pom)
                .doesNotContain(">com.fasterxml.jackson.core<")
                .contains(">tools.jackson.core<")
                .containsPattern("3\\.\\d+\\.\\d+")
                .actual())
          )
        );
    }

    @Test
    void jacksonModuleKotlin() {
        rewriteRun(
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <dependencies>
                      <dependency>
                          <groupId>com.fasterxml.jackson.module</groupId>
                          <artifactId>jackson-module-kotlin</artifactId>
                          <version>2.19.0</version>
                      </dependency>
                  </dependencies>
              </project>
              """,
            spec -> spec.after(pom ->
              assertThat(pom)
                .doesNotContain(">com.fasterxml.jackson.module<")
                .contains(">tools.jackson.module<")
                .containsPattern("3\\.\\d+\\.\\d+")
                .actual())
          )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"jackson-module-afterburner", "jackson-module-blackbird"})
    void jacksonModuleAfterburnerAndBlackbirdKeepTheirArtifactId(String artifact) {
        rewriteRun(
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <dependencies>
                      <dependency>
                          <groupId>com.fasterxml.jackson.module</groupId>
                          <artifactId>%s</artifactId>
                          <version>2.19.0</version>
                      </dependency>
                  </dependencies>
              </project>
              """.formatted(artifact),
            spec -> spec.after(pom ->
              assertThat(pom)
                .doesNotContain(">com.fasterxml.jackson.module<")
                .contains(">tools.jackson.module<")
                .contains(">%s<".formatted(artifact))
                .containsPattern("3\\.\\d+\\.\\d+")
                .actual())
          )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"_2.12", "_2.13", "_3"})
    void jacksonModuleScala(String artifactSuffix) {
        rewriteRun(
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <dependencies>
                      <dependency>
                          <groupId>com.fasterxml.jackson.module</groupId>
                          <artifactId>jackson-module-scala%s</artifactId>
                          <version>2.19.0</version>
                      </dependency>
                  </dependencies>
              </project>
              """.formatted(artifactSuffix),
            spec -> spec.after(pom -> assertThat(pom)
              .doesNotContain(">com.fasterxml.jackson.module<")
              .contains(">tools.jackson.module<")
              .containsPattern("3\\.\\d+\\.\\d+")
              .actual())
          )
        );
    }

    @Test
    void jacksonBom() {
        rewriteRun(
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <dependencyManagement>
                    <dependencies>
                      <dependency>
                          <groupId>com.fasterxml.jackson</groupId>
                          <artifactId>jackson-bom</artifactId>
                          <version>2.19.0</version>
                          <scope>import</scope>
                          <type>pom</type>
                      </dependency>
                    </dependencies>
                  </dependencyManagement>
              </project>
              """,
            spec -> spec.after(pom ->
              assertThat(pom)
                .doesNotContain(">com.fasterxml.jackson<")
                .contains(">tools.jackson<")
                .containsPattern("3\\.\\d+\\.\\d+")
                .actual())
          )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
      "com.fasterxml.jackson.module:jackson-module-parameter-names",
      "com.fasterxml.jackson.datatype:jackson-datatype-jdk8",
      "com.fasterxml.jackson.datatype:jackson-datatype-jsr310"})
    void builtInModuleRemovedAndDatabindAddedWhenUsed(String module) {
        String[] ga = module.split(":");
        rewriteRun(
          spec -> spec.parser(JavaParser.fromJavaVersion().classpath("jackson-core", "jackson-databind")),
          mavenProject("project",
            srcMainJava(
              //language=java
              java(
                """
                  import com.fasterxml.jackson.databind.ObjectMapper;

                  class A {
                      ObjectMapper mapper;
                  }
                  """,
                """
                  import tools.jackson.databind.ObjectMapper;

                  class A {
                      ObjectMapper mapper;
                  }
                  """
              )
            ),
            pomXml(
              //language=xml
              """
                <project>
                    <modelVersion>4.0.0</modelVersion>
                    <groupId>org.example</groupId>
                    <artifactId>example</artifactId>
                    <version>1.0.0</version>
                    <dependencies>
                        <dependency>
                            <groupId>%s</groupId>
                            <artifactId>%s</artifactId>
                            <version>2.19.0</version>
                        </dependency>
                    </dependencies>
                </project>
                """.formatted(ga[0], ga[1]),
              spec -> spec.after(pom ->
                assertThat(pom)
                  .doesNotContain(ga[1])
                  .contains(">tools.jackson.core<")
                  .containsOnlyOnce(">jackson-databind<")
                  .containsPattern("3\\.\\d+\\.\\d+")
                  .actual())
            )
          )
        );
    }

    @Test
    void scopedBuiltInModulesRemovedRatherThanRemappedOntoDatabind() {
        rewriteRun(
          spec -> spec.parser(JavaParser.fromJavaVersion().classpath("jackson-core", "jackson-databind")),
          mavenProject("project",
            srcMainJava(
              //language=java
              java(
                """
                  import com.fasterxml.jackson.databind.ObjectMapper;

                  class A {
                      ObjectMapper mapper;
                  }
                  """,
                """
                  import tools.jackson.databind.ObjectMapper;

                  class A {
                      ObjectMapper mapper;
                  }
                  """
              )
            ),
            pomXml(
              //language=xml
              """
                <project>
                    <modelVersion>4.0.0</modelVersion>
                    <groupId>org.example</groupId>
                    <artifactId>example</artifactId>
                    <version>1.0.0</version>
                    <dependencyManagement>
                        <dependencies>
                            <dependency>
                                <groupId>tools.jackson</groupId>
                                <artifactId>jackson-bom</artifactId>
                                <version>3.1.4</version>
                                <type>pom</type>
                                <scope>import</scope>
                            </dependency>
                        </dependencies>
                    </dependencyManagement>
                    <dependencies>
                        <dependency>
                            <groupId>io.swagger.core.v3</groupId>
                            <artifactId>swagger-core</artifactId>
                            <version>2.2.20</version>
                        </dependency>
                        <dependency>
                            <groupId>com.fasterxml.jackson.datatype</groupId>
                            <artifactId>jackson-datatype-jsr310</artifactId>
                            <version>2.19.0</version>
                            <scope>test</scope>
                        </dependency>
                    </dependencies>
                </project>
                """,
              """
                <project>
                    <modelVersion>4.0.0</modelVersion>
                    <groupId>org.example</groupId>
                    <artifactId>example</artifactId>
                    <version>1.0.0</version>
                    <dependencyManagement>
                        <dependencies>
                            <dependency>
                                <groupId>tools.jackson</groupId>
                                <artifactId>jackson-bom</artifactId>
                                <version>3.1.4</version>
                                <type>pom</type>
                                <scope>import</scope>
                            </dependency>
                        </dependencies>
                    </dependencyManagement>
                    <dependencies>
                        <dependency>
                            <groupId>io.swagger.core.v3</groupId>
                            <artifactId>swagger-core</artifactId>
                            <version>2.2.20</version>
                        </dependency>
                        <dependency>
                            <groupId>tools.jackson.core</groupId>
                            <artifactId>jackson-databind</artifactId>
                        </dependency>
                    </dependencies>
                </project>
                """
            )
          )
        );
    }

    @Test
    void managedBuiltInModuleRemovedAndDatabindAddedWhenUsed() {
        rewriteRun(
          spec -> spec.parser(JavaParser.fromJavaVersion().classpath("jackson-core", "jackson-databind")),
          mavenProject("project",
            srcMainJava(
              //language=java
              java(
                """
                  import com.fasterxml.jackson.databind.ObjectMapper;

                  class A {
                      ObjectMapper mapper;
                  }
                  """,
                """
                  import tools.jackson.databind.ObjectMapper;

                  class A {
                      ObjectMapper mapper;
                  }
                  """
              )
            ),
            pomXml(
              //language=xml
              """
                <project>
                    <modelVersion>4.0.0</modelVersion>
                    <groupId>org.example</groupId>
                    <artifactId>example</artifactId>
                    <version>1.0.0</version>
                    <dependencyManagement>
                        <dependencies>
                            <dependency>
                                <groupId>com.fasterxml.jackson.datatype</groupId>
                                <artifactId>jackson-datatype-jsr310</artifactId>
                                <version>2.19.0</version>
                            </dependency>
                        </dependencies>
                    </dependencyManagement>
                    <dependencies>
                        <dependency>
                            <groupId>com.fasterxml.jackson.datatype</groupId>
                            <artifactId>jackson-datatype-jsr310</artifactId>
                        </dependency>
                    </dependencies>
                </project>
                """,
              spec -> spec.after(pom ->
                assertThat(pom)
                  .doesNotContain("jackson-datatype-jsr310")
                  .doesNotContain("<dependencyManagement>")
                  .contains(">tools.jackson.core<")
                  .containsOnlyOnce(">jackson-databind<")
                  .containsPattern("3\\.\\d+\\.\\d+")
                  .actual())
            )
          )
        );
    }

    @Test
    void addJackson3ArtifactsForTypesOnlyResolvedTransitively() {
        rewriteRun(
          spec -> spec.parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
            "jackson-core-2",
            "jackson-databind-2",
            "jackson-dataformat-yaml-2")),
          mavenProject("project",
            srcMainJava(
              //language=java
              java(
                """
                  import com.fasterxml.jackson.databind.ObjectMapper;
                  import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;

                  class A {
                      ObjectMapper mapper = new YAMLMapper();
                  }
                  """,
                """
                  import tools.jackson.databind.ObjectMapper;
                  import tools.jackson.dataformat.yaml.YAMLMapper;

                  class A {
                      ObjectMapper mapper = new YAMLMapper();
                  }
                  """
              )
            ),
            pomXml(
              //language=xml
              """
                <project>
                    <modelVersion>4.0.0</modelVersion>
                    <groupId>org.example</groupId>
                    <artifactId>example</artifactId>
                    <version>1.0.0</version>
                    <dependencyManagement>
                        <dependencies>
                            <dependency>
                                <groupId>tools.jackson</groupId>
                                <artifactId>jackson-bom</artifactId>
                                <version>3.1.4</version>
                                <type>pom</type>
                                <scope>import</scope>
                            </dependency>
                        </dependencies>
                    </dependencyManagement>
                    <dependencies>
                        <dependency>
                            <groupId>io.swagger.core.v3</groupId>
                            <artifactId>swagger-core</artifactId>
                            <version>2.2.20</version>
                        </dependency>
                    </dependencies>
                </project>
                """,
              """
                <project>
                    <modelVersion>4.0.0</modelVersion>
                    <groupId>org.example</groupId>
                    <artifactId>example</artifactId>
                    <version>1.0.0</version>
                    <dependencyManagement>
                        <dependencies>
                            <dependency>
                                <groupId>tools.jackson</groupId>
                                <artifactId>jackson-bom</artifactId>
                                <version>3.1.4</version>
                                <type>pom</type>
                                <scope>import</scope>
                            </dependency>
                        </dependencies>
                    </dependencyManagement>
                    <dependencies>
                        <dependency>
                            <groupId>io.swagger.core.v3</groupId>
                            <artifactId>swagger-core</artifactId>
                            <version>2.2.20</version>
                        </dependency>
                        <dependency>
                            <groupId>tools.jackson.core</groupId>
                            <artifactId>jackson-databind</artifactId>
                        </dependency>
                        <dependency>
                            <groupId>tools.jackson.dataformat</groupId>
                            <artifactId>jackson-dataformat-yaml</artifactId>
                        </dependency>
                    </dependencies>
                </project>
                """
            )
          )
        );
    }

    @Issue("https://github.com/openrewrite/rewrite-jackson/issues/37")
    @Test
    void noDuplicateJacksonDatabindDependencies() {
        rewriteRun(
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <dependencies>
                      <dependency>
                          <groupId>com.fasterxml.jackson.core</groupId>
                          <artifactId>jackson-databind</artifactId>
                          <version>2.19.0</version>
                      </dependency>
                      <dependency>
                          <groupId>com.fasterxml.jackson.datatype</groupId>
                          <artifactId>jackson-datatype-jsr310</artifactId>
                          <version>2.19.0</version>
                      </dependency>
                  </dependencies>
              </project>
              """,
            spec -> spec.after(pom ->
              assertThat(pom)
                .doesNotContain(">com.fasterxml.jackson.core<")
                .doesNotContain(">com.fasterxml.jackson.datatype<")
                .doesNotContain(">jackson-datatype-jsr310<")
                .contains(">tools.jackson.core<")
                .containsOnlyOnce(">jackson-databind<")
                .containsPattern("3\\.\\d+\\.\\d+")
                .actual())
          )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"yaml", "xml", "csv", "cbor", "avro", "smile", "ion"})
    void jacksonDataformats(String format) {
        rewriteRun(
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <dependencies>
                      <dependency>
                          <groupId>com.fasterxml.jackson.dataformat</groupId>
                          <artifactId>jackson-dataformat-%s</artifactId>
                          <version>2.19.0</version>
                      </dependency>
                  </dependencies>
              </project>
              """.formatted(format),
            spec -> spec.after(pom ->
              assertThat(pom)
                .doesNotContain(">com.fasterxml.jackson.dataformat<")
                .contains(">tools.jackson.dataformat<")
                .containsPattern("3\\.\\d+\\.\\d+")
                .actual())
          )
        );
    }

    @Test
    void jacksonDataformatWithManagedDependencies() {
        rewriteRun(
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <properties>
                      <jackson.version>2.19.1</jackson.version>
                  </properties>
                  <dependencyManagement>
                      <dependencies>
                          <dependency>
                              <groupId>com.fasterxml.jackson.dataformat</groupId>
                              <artifactId>jackson-dataformat-yaml</artifactId>
                              <version>${jackson.version}</version>
                          </dependency>
                      </dependencies>
                  </dependencyManagement>
                  <dependencies>
                      <dependency>
                          <groupId>com.fasterxml.jackson.dataformat</groupId>
                          <artifactId>jackson-dataformat-yaml</artifactId>
                      </dependency>
                  </dependencies>
              </project>
              """,
            spec -> spec.after(pom ->
              assertThat(pom)
                .doesNotContain(">com.fasterxml.jackson.dataformat<")
                .contains(">tools.jackson.dataformat<")
                .contains(">jackson-dataformat-yaml<")
                .doesNotContain(">*<")
                .containsPattern("3\\.\\d+\\.\\d+")
                .actual())
          )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"jackson-datatype-eclipse-collections", "jackson-datatype-guava", "jackson-datatype-hibernate4",
      "jackson-datatype-hibernate5", "jackson-datatype-hibernate5-jakarta", "jackson-datatype-hibernate6", "jackson-datatype-hibernate7",
      "jackson-datatype-hppc", "jackson-datatype-javax-money", "jackson-datatype-jakarta-jsonp", "jackson-datatype-jaxrs",
      "jackson-datatype-joda", "jackson-datatype-joda-money", "jackson-datatype-json-org", "jackson-datatype-jsr353",
      "jackson-datatype-moneta", "jackson-datatype-pcollections"})
    void datatypeMigrated(String artifact) {
        rewriteRun(
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <dependencies>
                      <dependency>
                          <groupId>com.fasterxml.jackson.datatype</groupId>
                          <artifactId>%s</artifactId>
                          <version>2.20.0</version>
                      </dependency>
                  </dependencies>
              </project>
              """.formatted(artifact),
            spec -> spec.after(pom ->
              assertThat(pom)
                .doesNotContain(">com.fasterxml.jackson.datatype<")
                .contains(">tools.jackson.datatype<")
                .containsPattern("3\\.\\d+\\.\\d+")
                .actual())
          )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"jackson-jaxrs-base", "jackson-jaxrs-cbor-provider", "jackson-jaxrs-json-provider",
      "jackson-jaxrs-smile-provider", "jackson-jaxrs-xml-provider", "jackson-jaxrs-yaml-provider"})
    void jaxrsMigrated(String artifact) {
        rewriteRun(
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <dependencies>
                      <dependency>
                          <groupId>com.fasterxml.jackson.jaxrs</groupId>
                          <artifactId>%s</artifactId>
                          <version>2.20.0</version>
                      </dependency>
                  </dependencies>
              </project>
              """.formatted(artifact),
            spec -> spec.after(pom ->
              assertThat(pom)
                .doesNotContain(">com.fasterxml.jackson.jaxrs<")
                .contains(">tools.jackson.jaxrs<")
                .containsPattern("3\\.\\d+\\.\\d+")
                .actual())
          )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"jackson-jakarta-rs-base", "jackson-jakarta-rs-cbor-provider", "jackson-jakarta-rs-json-provider",
      "jackson-jakarta-rs-smile-provider", "jackson-jakarta-rs-xml-provider", "jackson-jakarta-rs-yaml-provider"})
    void jakartaRsMigrated(String artifact) {
        rewriteRun(
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <dependencies>
                      <dependency>
                          <groupId>com.fasterxml.jackson.jakarta.rs</groupId>
                          <artifactId>%s</artifactId>
                          <version>2.20.0</version>
                      </dependency>
                  </dependencies>
              </project>
              """.formatted(artifact),
            spec -> spec.after(pom ->
              assertThat(pom)
                .doesNotContain(">com.fasterxml.jackson.jakarta.rs<")
                .contains(">tools.jackson.jakarta.rs<")
                .containsPattern("3\\.\\d+\\.\\d+")
                .actual())
          )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"jackson-jr-all", "jackson-jr-annotation-support", "jackson-jr-extension-javatime",
      "jackson-jr-objects", "jackson-jr-retrofit2", "jackson-jr-stree"})
    void jrMigrated(String artifact) {
        rewriteRun(
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>example</artifactId>
                  <version>1.0.0</version>
                  <dependencies>
                      <dependency>
                          <groupId>com.fasterxml.jackson.jr</groupId>
                          <artifactId>%s</artifactId>
                          <version>2.20.0</version>
                      </dependency>
                  </dependencies>
              </project>
              """.formatted(artifact),
            spec -> spec.after(pom ->
              assertThat(pom)
                .doesNotContain(">com.fasterxml.jackson.jr<")
                .contains(">tools.jackson.jr<")
                .containsPattern("3\\.\\d+\\.\\d+")
                .actual())
          )
        );
    }

    @Test
    void migrateModuleOnJackson3ThatStillUsesJackson2Types() {
        rewriteRun(
          spec -> spec.parser(JavaParser.fromJavaVersion()
            .classpathFromResources(new InMemoryExecutionContext(), "jackson-core-2", "jackson-databind-2")),
          mavenProject("project",
            srcMainJava(
              java(
                """
                  import com.fasterxml.jackson.databind.ObjectMapper;

                  class A {
                      ObjectMapper mapper = new ObjectMapper();
                  }
                  """,
                """
                  import tools.jackson.databind.ObjectMapper;
                  import tools.jackson.databind.json.JsonMapper;

                  class A {
                      ObjectMapper mapper = new JsonMapper();
                  }
                  """
              )
            ),
            pomXml(
              //language=xml
              """
                <project>
                    <modelVersion>4.0.0</modelVersion>
                    <groupId>org.example</groupId>
                    <artifactId>example</artifactId>
                    <version>1.0.0</version>
                    <dependencies>
                        <dependency>
                            <groupId>tools.jackson.core</groupId>
                            <artifactId>jackson-core</artifactId>
                            <version>3.0.0</version>
                        </dependency>
                        <dependency>
                            <groupId>com.fasterxml.jackson.core</groupId>
                            <artifactId>jackson-databind</artifactId>
                            <version>2.19.0</version>
                        </dependency>
                    </dependencies>
                </project>
                """,
              spec -> spec.after(pom ->
                assertThat(pom)
                  .doesNotContain(">com.fasterxml.jackson.core<")
                  .containsOnlyOnce(">jackson-databind<")
                  .actual())
            )
          )
        );
    }

    @Test
    void migrateParentOnJackson3WhenChildModuleStillUsesJackson2Types() {
        rewriteRun(
          spec -> spec.parser(JavaParser.fromJavaVersion()
            .classpathFromResources(new InMemoryExecutionContext(), "jackson-core-2", "jackson-databind-2")),
          pomXml(
            //language=xml
            """
              <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>org.example</groupId>
                  <artifactId>parent</artifactId>
                  <version>1.0.0</version>
                  <packaging>pom</packaging>
                  <modules>
                      <module>child</module>
                  </modules>
                  <dependencies>
                      <dependency>
                          <groupId>tools.jackson.core</groupId>
                          <artifactId>jackson-core</artifactId>
                          <version>3.0.0</version>
                      </dependency>
                      <dependency>
                          <groupId>com.fasterxml.jackson.core</groupId>
                          <artifactId>jackson-databind</artifactId>
                          <version>2.19.0</version>
                      </dependency>
                  </dependencies>
              </project>
              """,
            spec -> spec.after(pom ->
              assertThat(pom)
                .doesNotContain(">com.fasterxml.jackson.core<")
                .contains(">tools.jackson.core<")
                .containsOnlyOnce(">jackson-databind<")
                .actual())
          ),
          mavenProject("child",
            srcMainJava(
              java(
                """
                  import com.fasterxml.jackson.databind.ObjectMapper;

                  class A {
                      ObjectMapper mapper = new ObjectMapper();
                  }
                  """,
                """
                  import tools.jackson.databind.ObjectMapper;
                  import tools.jackson.databind.json.JsonMapper;

                  class A {
                      ObjectMapper mapper = new JsonMapper();
                  }
                  """
              )
            ),
            pomXml(
              //language=xml
              """
                <project>
                    <modelVersion>4.0.0</modelVersion>
                    <parent>
                        <groupId>org.example</groupId>
                        <artifactId>parent</artifactId>
                        <version>1.0.0</version>
                    </parent>
                    <artifactId>child</artifactId>
                </project>
                """
            )
          )
        );
    }

    @Nested
    class NoChange {

        @Issue("https://github.com/openrewrite/rewrite-jackson/issues/49")
        @Test
        void jsonSchemaModuleIsNotMigrated() {
            rewriteRun(
              //language=xml
              pomXml(
                """
                  <project>
                      <modelVersion>4.0.0</modelVersion>
                      <groupId>org.example</groupId>
                      <artifactId>example</artifactId>
                      <version>1.0.0</version>
                      <dependencies>
                          <dependency>
                              <groupId>com.fasterxml.jackson.module</groupId>
                              <artifactId>jackson-module-jsonSchema</artifactId>
                              <version>2.20.1</version>
                          </dependency>
                      </dependencies>
                  </project>
                  """
              )
            );
        }

        @Issue("https://github.com/openrewrite/rewrite-jackson/issues/170")
        @Test
        void keepJackson2DependenciesOfModuleAlreadyOnJackson3() {
            rewriteRun(
              spec -> spec.parser(JavaParser.fromJavaVersion()
                .classpathFromResources(new InMemoryExecutionContext(), "jackson-core-3", "jackson-databind-3")),
              mavenProject("project",
                srcMainJava(
                  java(
                    """
                      import tools.jackson.databind.ObjectMapper;

                      class A {
                          ObjectMapper mapper = new ObjectMapper();
                      }
                      """
                  )
                ),
                pomXml(
                  //language=xml
                  """
                    <project>
                        <modelVersion>4.0.0</modelVersion>
                        <groupId>org.example</groupId>
                        <artifactId>example</artifactId>
                        <version>1.0.0</version>
                        <dependencies>
                            <dependency>
                                <groupId>tools.jackson.core</groupId>
                                <artifactId>jackson-databind</artifactId>
                                <version>3.0.0</version>
                            </dependency>
                            <dependency>
                                <groupId>com.fasterxml.jackson.datatype</groupId>
                                <artifactId>jackson-datatype-jsr310</artifactId>
                                <version>2.15.2</version>
                            </dependency>
                        </dependencies>
                    </project>
                    """
                )
              )
            );
        }
    }
}
