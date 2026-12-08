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

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;

class UpdateAutoDetectVisibilityConfigurationTest implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(new UpdateAutoDetectVisibilityConfiguration())
          .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
            "jackson-annotations-2",
            "jackson-core-2",
            "jackson-databind-2"));
    }

    @DocumentExample
    @Test
    void disableAutoDetectFields() {
        rewriteRun(
          // language=java
          java(
            """
              import com.fasterxml.jackson.databind.MapperFeature;
              import com.fasterxml.jackson.databind.json.JsonMapper;

              class Test {
                  void configure() {
                      JsonMapper.builder()
                        .disable(MapperFeature.AUTO_DETECT_FIELDS)
                        .build();
                  }
              }
              """,
            """
              import com.fasterxml.jackson.annotation.JsonAutoDetect;
              import com.fasterxml.jackson.databind.json.JsonMapper;

              class Test {
                  void configure() {
                      JsonMapper.builder()
                        .changeDefaultVisibility(vc -> vc.withFieldVisibility(JsonAutoDetect.Visibility.NONE))
                        .build();
                  }
              }
              """
          )
        );
    }

    @Test
    void disableNonAutoDetectFeatureUnchanged() {
        rewriteRun(
          // language=java
          java(
            """
              import com.fasterxml.jackson.databind.MapperFeature;
              import com.fasterxml.jackson.databind.json.JsonMapper;

              class Test {
                  void configure() {
                      JsonMapper.builder()
                        .disable(MapperFeature.DEFAULT_VIEW_INCLUSION)
                        .build();
                  }
              }
              """
          )
        );
    }

    @Test
    void builderVisibility() {
        rewriteRun(
          // language=java
          java(
            """
              import com.fasterxml.jackson.annotation.JsonAutoDetect;
              import com.fasterxml.jackson.annotation.PropertyAccessor;
              import com.fasterxml.jackson.databind.json.JsonMapper;

              class Test {
                  void configure() {
                      JsonMapper.builder()
                        .visibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY)
                        .build();
                  }
              }
              """,
            """
              import com.fasterxml.jackson.annotation.JsonAutoDetect;
              import com.fasterxml.jackson.annotation.PropertyAccessor;
              import com.fasterxml.jackson.databind.json.JsonMapper;

              class Test {
                  void configure() {
                      JsonMapper.builder()
                        .changeDefaultVisibility(vc -> vc.withVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY))
                        .build();
                  }
              }
              """
          )
        );
    }
}
