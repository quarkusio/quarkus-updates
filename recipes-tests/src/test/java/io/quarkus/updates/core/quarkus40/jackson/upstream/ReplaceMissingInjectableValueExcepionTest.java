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
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;

class ReplaceMissingInjectableValueExcepionTest implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.quarkus.updates.core.quarkus40.jackson.upstream.ReplaceMissingInjectableValueExcepion")
          .parser(JavaParser.fromJavaVersion()
            .classpathFromResources(new InMemoryExecutionContext(), "jackson-core-3", "jackson-databind-3"));
    }

    @DocumentExample
    @Test
    void catchClause() {
        rewriteRun(
          //language=java
          java(
            """
              import tools.jackson.databind.exc.MissingInjectableValueExcepion;

              class Test {
                  boolean handle(Runnable r) {
                      try {
                          r.run();
                          return true;
                      } catch (MissingInjectableValueExcepion e) {
                          return false;
                      }
                  }
              }
              """,
            """
              import tools.jackson.databind.exc.MissingInjectableValueException;

              class Test {
                  boolean handle(Runnable r) {
                      try {
                          r.run();
                          return true;
                      } catch (MissingInjectableValueException e) {
                          return false;
                      }
                  }
              }
              """
          )
        );
    }

    @Test
    void fullyQualifiedUse() {
        rewriteRun(
          //language=java
          java(
            """
              class Test {
                  boolean isMissing(Exception e) {
                      return e instanceof tools.jackson.databind.exc.MissingInjectableValueExcepion;
                  }
              }
              """,
            """
              import tools.jackson.databind.exc.MissingInjectableValueException;

              class Test {
                  boolean isMissing(Exception e) {
                      return e instanceof MissingInjectableValueException;
                  }
              }
              """
          )
        );
    }

    @Nested
    class NoChange {
        @Test
        void alreadyCorrectlySpelled() {
            rewriteRun(
              //language=java
              java(
                """
                  import tools.jackson.databind.exc.MissingInjectableValueException;

                  class Test {
                      boolean isMissing(Exception e) {
                          return e instanceof MissingInjectableValueException;
                      }
                  }
                  """
              )
            );
        }
    }
}
