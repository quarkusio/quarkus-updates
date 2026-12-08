/*
 * Copyright 2026 the original author or authors.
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
import org.openrewrite.DocumentExample;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;

class AddJsonCreatorToPrivateConstructorsTest implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(new AddJsonCreatorToPrivateConstructors())
          .parser(JavaParser.fromJavaVersion().classpath("jackson-annotations"));
    }

    @DocumentExample
    @Test
    void privateConstructorWithJsonPropertyParams() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.annotation.JsonProperty;

              class Model {
                  private final String name;
                  private final int age;

                  private Model(@JsonProperty("name") String name, @JsonProperty("age") int age) {
                      this.name = name;
                      this.age = age;
                  }
              }
              """,
            """
              import com.fasterxml.jackson.annotation.JsonCreator;
              import com.fasterxml.jackson.annotation.JsonProperty;

              class Model {
                  private final String name;
                  private final int age;

                  @JsonCreator
                  private Model(@JsonProperty("name") String name, @JsonProperty("age") int age) {
                      this.name = name;
                      this.age = age;
                  }
              }
              """
          )
        );
    }

    @Test
    void packagePrivateConstructorWithJsonPropertyParams() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.annotation.JsonProperty;

              class Model {
                  private final String name;

                  Model(@JsonProperty("name") String name) {
                      this.name = name;
                  }
              }
              """,
            """
              import com.fasterxml.jackson.annotation.JsonCreator;
              import com.fasterxml.jackson.annotation.JsonProperty;

              class Model {
                  private final String name;

                  @JsonCreator
                  Model(@JsonProperty("name") String name) {
                      this.name = name;
                  }
              }
              """
          )
        );
    }

    @Test
    void protectedConstructorWithJsonPropertyParams() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.annotation.JsonProperty;

              class Model {
                  private final String name;

                  protected Model(@JsonProperty("name") String name) {
                      this.name = name;
                  }
              }
              """,
            """
              import com.fasterxml.jackson.annotation.JsonCreator;
              import com.fasterxml.jackson.annotation.JsonProperty;

              class Model {
                  private final String name;

                  @JsonCreator
                  protected Model(@JsonProperty("name") String name) {
                      this.name = name;
                  }
              }
              """
          )
        );
    }

    @Test
    void addJsonCreatorToConstructorWithoutJsonPropertyOnParamsInJacksonAnnotatedClass() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.annotation.JsonProperty;

              class Model {
                  @JsonProperty("name")
                  private String name;

                  private Model(String name) {
                      this.name = name;
                  }
              }
              """,
            """
              import com.fasterxml.jackson.annotation.JsonCreator;
              import com.fasterxml.jackson.annotation.JsonProperty;

              class Model {
                  @JsonProperty("name")
                  private String name;

                  @JsonCreator
                  private Model(String name) {
                      this.name = name;
                  }
              }
              """
          )
        );
    }

    @Test
    void addJsonCreatorWhenClassHasJsonIgnore() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.annotation.JsonIgnore;

              class Model {
                  private final String name;
                  @JsonIgnore
                  private final String secret;

                  private Model(String name, String secret) {
                      this.name = name;
                      this.secret = secret;
                  }
              }
              """,
            """
              import com.fasterxml.jackson.annotation.JsonCreator;
              import com.fasterxml.jackson.annotation.JsonIgnore;

              class Model {
                  private final String name;
                  @JsonIgnore
                  private final String secret;

                  @JsonCreator
                  private Model(String name, String secret) {
                      this.name = name;
                      this.secret = secret;
                  }
              }
              """
          )
        );
    }

    @Test
    void addJsonCreatorWhenClassHasClassLevelAnnotation() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.annotation.JsonInclude;

              @JsonInclude(JsonInclude.Include.NON_NULL)
              class Model {
                  private final String name;

                  private Model(String name) {
                      this.name = name;
                  }
              }
              """,
            """
              import com.fasterxml.jackson.annotation.JsonCreator;
              import com.fasterxml.jackson.annotation.JsonInclude;

              @JsonInclude(JsonInclude.Include.NON_NULL)
              class Model {
                  private final String name;

                  @JsonCreator
                  private Model(String name) {
                      this.name = name;
                  }
              }
              """
          )
        );
    }

    @Nested
    class NoChange {

        @Test
        void doNotChangePublicConstructor() {
            rewriteRun(
              //language=java
              java(
                """
                  import com.fasterxml.jackson.annotation.JsonProperty;

                  class Model {
                      private final String name;

                      public Model(@JsonProperty("name") String name) {
                          this.name = name;
                      }
                  }
                  """
              )
            );
        }

        @Test
        void doNotChangeAlreadyAnnotatedWithJsonCreator() {
            rewriteRun(
              //language=java
              java(
                """
                  import com.fasterxml.jackson.annotation.JsonCreator;
                  import com.fasterxml.jackson.annotation.JsonProperty;

                  class Model {
                      private final String name;

                      @JsonCreator
                      private Model(@JsonProperty("name") String name) {
                          this.name = name;
                      }
                  }
                  """
              )
            );
        }

        @Test
        void doNotAddSecondCreatorWhenFactoryMethodIsAnnotated() {
            rewriteRun(
              //language=java
              java(
                """
                  import com.fasterxml.jackson.annotation.JsonCreator;
                  import java.util.function.Supplier;

                  public class Cell<T> {
                      private T value;
                      private Supplier<T> loader;

                      private Cell(T value, Supplier<T> loader) {
                          this.value = value;
                          this.loader = loader;
                      }

                      @JsonCreator
                      public static <T> Cell<T> cell(T value) {
                          return new Cell<>(value, null);
                      }
                  }
                  """
              )
            );
        }

        @Test
        void doNotChangeNoArgConstructor() {
            rewriteRun(
              //language=java
              java(
                """
                  import com.fasterxml.jackson.annotation.JsonProperty;

                  class Model {
                      @JsonProperty("name")
                      private String name;

                      private Model() {
                      }
                  }
                  """
              )
            );
        }

        @Test
        void doNotChangeClassWithoutJacksonAnnotations() {
            rewriteRun(
              //language=java
              java(
                """
                  class Model {
                      private final String name;

                      private Model(String name) {
                          this.name = name;
                      }
                  }
                  """
              )
            );
        }
    }
}
