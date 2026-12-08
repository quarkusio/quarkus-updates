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

class IOExceptionToJacksonExceptionTest implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(new IOExceptionToJacksonException())
          .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
            "jackson-core-2",
            "jackson-databind-2",
            "jackson-core-3",
            "jackson-databind-3"));
    }

    @DocumentExample
    @Test
    void objectMapperReadValue() {
        rewriteRun(
          java(
            """
              import java.io.IOException;
              import com.fasterxml.jackson.databind.ObjectMapper;

              class Test {
                  void deserialize(byte[] data) {
                      ObjectMapper objectMapper = new ObjectMapper();
                      try {
                          objectMapper.readValue(data, String.class);
                      } catch (IOException e) {
                          throw new RuntimeException("IO exception", e);
                      }
                  }
              }
              """,
            """
              import com.fasterxml.jackson.databind.ObjectMapper;
              import tools.jackson.core.JacksonException;

              class Test {
                  void deserialize(byte[] data) {
                      ObjectMapper objectMapper = new ObjectMapper();
                      try {
                          objectMapper.readValue(data, String.class);
                      } catch (JacksonException e) {
                          throw new RuntimeException("IO exception", e);
                      }
                  }
              }
              """
          )
        );
    }

    @Test
    void objectMapperWriteValueAsString() {
        rewriteRun(
          java(
            """
              import java.io.IOException;
              import com.fasterxml.jackson.databind.ObjectMapper;

              class Test {
                  String serialize(Object obj) {
                      ObjectMapper mapper = new ObjectMapper();
                      try {
                          return mapper.writeValueAsString(obj);
                      } catch (IOException e) {
                          throw new RuntimeException(e);
                      }
                  }
              }
              """,
            """
              import com.fasterxml.jackson.databind.ObjectMapper;
              import tools.jackson.core.JacksonException;

              class Test {
                  String serialize(Object obj) {
                      ObjectMapper mapper = new ObjectMapper();
                      try {
                          return mapper.writeValueAsString(obj);
                      } catch (JacksonException e) {
                          throw new RuntimeException(e);
                      }
                  }
              }
              """
          )
        );
    }

    @Test
    void objectWriterWriteValueAsBytes() {
        rewriteRun(
          java(
            """
              import java.io.IOException;
              import com.fasterxml.jackson.databind.ObjectMapper;
              import com.fasterxml.jackson.databind.ObjectWriter;

              class Test {
                  byte[] write(Object obj) {
                      ObjectWriter writer = new ObjectMapper().writer();
                      try {
                          return writer.writeValueAsBytes(obj);
                      } catch (IOException e) {
                          throw new RuntimeException(e);
                      }
                  }
              }
              """,
            """
              import com.fasterxml.jackson.databind.ObjectMapper;
              import com.fasterxml.jackson.databind.ObjectWriter;
              import tools.jackson.core.JacksonException;

              class Test {
                  byte[] write(Object obj) {
                      ObjectWriter writer = new ObjectMapper().writer();
                      try {
                          return writer.writeValueAsBytes(obj);
                      } catch (JacksonException e) {
                          throw new RuntimeException(e);
                      }
                  }
              }
              """
          )
        );
    }

    @Test
    void multiCatchWhenMixedIOSources() {
        rewriteRun(
          // the multi-catch parameter keeps the `IOException` type, where javac gives it the alternatives' common supertype
          java(
            """
              import java.io.IOException;
              import java.io.FileInputStream;
              import com.fasterxml.jackson.databind.ObjectMapper;

              class Test {
                  void readAndDeserialize() {
                      ObjectMapper mapper = new ObjectMapper();
                      try {
                          byte[] data = new FileInputStream("data.json").readAllBytes();
                          mapper.readValue(data, String.class);
                      } catch (IOException e) {
                          throw new RuntimeException(e);
                      }
                  }
              }
              """,
            """
              import java.io.IOException;
              import java.io.FileInputStream;
              import com.fasterxml.jackson.databind.ObjectMapper;
              import tools.jackson.core.JacksonException;

              class Test {
                  void readAndDeserialize() {
                      ObjectMapper mapper = new ObjectMapper();
                      try {
                          byte[] data = new FileInputStream("data.json").readAllBytes();
                          mapper.readValue(data, String.class);
                      } catch (JacksonException | IOException e) {
                          throw new RuntimeException(e);
                      }
                  }
              }
              """
          )
        );
    }

    @Test
    void expandExistingMultiCatchWithJacksonException() {
        rewriteRun(
          java(
            """
              import java.io.FileInputStream;
              import java.io.IOException;
              import java.net.URI;
              import java.net.URISyntaxException;
              import com.fasterxml.jackson.databind.ObjectMapper;

              class Test {
                  void readAndDeserialize(String address) {
                      ObjectMapper mapper = new ObjectMapper();
                      try {
                          URI uri = new URI(address);
                          byte[] data = new FileInputStream("data.json").readAllBytes();
                          mapper.readValue(data, String.class);
                      } catch (URISyntaxException | IOException e) {
                          throw new RuntimeException(e);
                      }
                  }
              }
              """,
            """
              import java.io.FileInputStream;
              import java.io.IOException;
              import java.net.URI;
              import java.net.URISyntaxException;
              import com.fasterxml.jackson.databind.ObjectMapper;
              import tools.jackson.core.JacksonException;

              class Test {
                  void readAndDeserialize(String address) {
                      ObjectMapper mapper = new ObjectMapper();
                      try {
                          URI uri = new URI(address);
                          byte[] data = new FileInputStream("data.json").readAllBytes();
                          mapper.readValue(data, String.class);
                      } catch (URISyntaxException | JacksonException | IOException e) {
                          throw new RuntimeException(e);
                      }
                  }
              }
              """
          )
        );
    }

    @Test
    void wrapCaughtExceptionPassedOnAsIOException() {
        rewriteRun(
          // the output's `new UncheckedIOException(new IOException(e))` has a constructor taking `JacksonException`, which the class doesn't declare
          java(
            """
              import com.fasterxml.jackson.databind.ObjectMapper;
              import java.io.IOException;
              import java.io.UncheckedIOException;

              class KafkaSqlKeySerializer {
                  ObjectMapper mapper = new ObjectMapper();

                  byte[] serialize(Object o) {
                      try {
                          return mapper.writeValueAsBytes(o);
                      } catch (IOException e) {
                          throw new UncheckedIOException(e);
                      }
                  }
              }
              """,
            """
              import com.fasterxml.jackson.databind.ObjectMapper;
              import tools.jackson.core.JacksonException;

              import java.io.IOException;
              import java.io.UncheckedIOException;

              class KafkaSqlKeySerializer {
                  ObjectMapper mapper = new ObjectMapper();

                  byte[] serialize(Object o) {
                      try {
                          return mapper.writeValueAsBytes(o);
                      } catch (JacksonException e) {
                          throw new UncheckedIOException(new IOException(e));
                      }
                  }
              }
              """
          )
        );
    }

    @Test
    void multiCatchWhenTryWithResourcesClosesCloseable() {
        rewriteRun(
          // the multi-catch parameter keeps the `IOException` type, where javac gives it the alternatives' common supertype
          java(
            """
              import java.io.IOException;
              import java.io.InputStream;
              import com.fasterxml.jackson.databind.ObjectMapper;

              class Test {
                  ObjectMapper objectMapper = new ObjectMapper();

                  String read(InputStream in) {
                      try (var is = in) {
                          return objectMapper.readValue(is, String.class);
                      } catch (IOException ex) {
                          throw new IllegalStateException(ex);
                      }
                  }
              }
              """,
            """
              import java.io.IOException;
              import java.io.InputStream;
              import com.fasterxml.jackson.databind.ObjectMapper;
              import tools.jackson.core.JacksonException;

              class Test {
                  ObjectMapper objectMapper = new ObjectMapper();

                  String read(InputStream in) {
                      try (var is = in) {
                          return objectMapper.readValue(is, String.class);
                      } catch (JacksonException | IOException ex) {
                          throw new IllegalStateException(ex);
                      }
                  }
              }
              """
          )
        );
    }

    @Test
    void multiCatchWhenTryWithResourcesInitializerThrowsIOException() {
        rewriteRun(
          // the multi-catch parameter keeps the `IOException` type, where javac gives it the alternatives' common supertype
          java(
            """
              import java.io.IOException;
              import java.nio.file.Files;
              import java.nio.file.Path;
              import java.util.stream.Stream;
              import com.fasterxml.jackson.databind.ObjectMapper;

              class Test {
                  ObjectMapper objectMapper = new ObjectMapper();

                  long count(Path dir) {
                      try (Stream<Path> files = Files.list(dir)) {
                          return files.map(f -> objectMapper.convertValue(f, String.class)).count();
                      } catch (IOException ex) {
                          throw new IllegalStateException(ex);
                      }
                  }
              }
              """,
            """
              import java.io.IOException;
              import java.nio.file.Files;
              import java.nio.file.Path;
              import java.util.stream.Stream;
              import com.fasterxml.jackson.databind.ObjectMapper;
              import tools.jackson.core.JacksonException;

              class Test {
                  ObjectMapper objectMapper = new ObjectMapper();

                  long count(Path dir) {
                      try (Stream<Path> files = Files.list(dir)) {
                          return files.map(f -> objectMapper.convertValue(f, String.class)).count();
                      } catch (JacksonException | IOException ex) {
                          throw new IllegalStateException(ex);
                      }
                  }
              }
              """
          )
        );
    }

    @Test
    void narrowWhenTryWithResourcesCloseThrowsNoIOException() {
        rewriteRun(
          java(
            """
              import java.io.IOException;
              import java.util.Scanner;
              import com.fasterxml.jackson.databind.ObjectMapper;

              class Test {
                  ObjectMapper objectMapper = new ObjectMapper();

                  String read(String json) {
                      try (Scanner scanner = new Scanner(json)) {
                          return objectMapper.readValue(scanner.nextLine(), String.class);
                      } catch (IOException ex) {
                          throw new IllegalStateException(ex);
                      }
                  }
              }
              """,
            """
              import java.util.Scanner;
              import com.fasterxml.jackson.databind.ObjectMapper;
              import tools.jackson.core.JacksonException;

              class Test {
                  ObjectMapper objectMapper = new ObjectMapper();

                  String read(String json) {
                      try (Scanner scanner = new Scanner(json)) {
                          return objectMapper.readValue(scanner.nextLine(), String.class);
                      } catch (JacksonException ex) {
                          throw new IllegalStateException(ex);
                      }
                  }
              }
              """
          )
        );
    }

    @Test
    void multiCatchWhenIOExceptionIsThrownInsideAnArgument() {
        rewriteRun(
          // the multi-catch parameter keeps the `IOException` type, where javac gives it the alternatives' common supertype
          java(
            """
              import java.io.IOException;
              import java.io.InputStream;
              import java.nio.charset.StandardCharsets;
              import com.fasterxml.jackson.databind.ObjectMapper;

              class Test {
                  ObjectMapper objectMapper = new ObjectMapper();

                  String read(InputStream in) {
                      try {
                          var json = new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("x", "y");
                          return objectMapper.readValue(json, String.class);
                      } catch (IOException ex) {
                          throw new IllegalStateException(ex);
                      }
                  }
              }
              """,
            """
              import java.io.IOException;
              import java.io.InputStream;
              import java.nio.charset.StandardCharsets;
              import com.fasterxml.jackson.databind.ObjectMapper;
              import tools.jackson.core.JacksonException;

              class Test {
                  ObjectMapper objectMapper = new ObjectMapper();

                  String read(InputStream in) {
                      try {
                          var json = new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("x", "y");
                          return objectMapper.readValue(json, String.class);
                      } catch (JacksonException | IOException ex) {
                          throw new IllegalStateException(ex);
                      }
                  }
              }
              """
          )
        );
    }

    private static final String SNEAKY_THROWS =
      """
        package lombok;
        import java.lang.annotation.*;
        @Target({ElementType.METHOD, ElementType.CONSTRUCTOR})
        @Retention(RetentionPolicy.SOURCE)
        public @interface SneakyThrows {
            Class<? extends Throwable>[] value() default java.lang.Throwable.class;
        }
        """;

    @Test
    void removeSneakyThrowsOfIOException() {
        rewriteRun(
          spec -> spec.parser(JavaParser.fromJavaVersion()
            .classpathFromResources(new InMemoryExecutionContext(), "jackson-core-2", "jackson-databind-2")
            .dependsOn(SNEAKY_THROWS)),
          java(
            """
              import java.io.IOException;
              import java.util.Currency;
              import com.fasterxml.jackson.databind.JsonNode;
              import com.fasterxml.jackson.databind.ObjectMapper;
              import lombok.SneakyThrows;

              class Test {
                  ObjectMapper objectMapper = new ObjectMapper();

                  @SneakyThrows(value = IOException.class)
                  private Currency mapRate(JsonNode currency) {
                      return objectMapper.readValue(currency.toString(), Currency.class);
                  }

                  @SneakyThrows({IOException.class, InterruptedException.class})
                  private Currency mapRateLater(JsonNode currency) {
                      Thread.sleep(10);
                      return objectMapper.readValue(currency.toString(), Currency.class);
                  }
              }
              """,
            """
              import java.util.Currency;
              import com.fasterxml.jackson.databind.JsonNode;
              import com.fasterxml.jackson.databind.ObjectMapper;
              import lombok.SneakyThrows;

              class Test {
                  ObjectMapper objectMapper = new ObjectMapper();

                  private Currency mapRate(JsonNode currency) {
                      return objectMapper.readValue(currency.toString(), Currency.class);
                  }

                  @SneakyThrows({InterruptedException.class})
                  private Currency mapRateLater(JsonNode currency) {
                      Thread.sleep(10);
                      return objectMapper.readValue(currency.toString(), Currency.class);
                  }
              }
              """
          )
        );
    }

    @Test
    void removeImportOfSneakyThrowsWhenNoLongerUsed() {
        rewriteRun(
          spec -> spec.parser(JavaParser.fromJavaVersion()
            .classpathFromResources(new InMemoryExecutionContext(), "jackson-core-2", "jackson-databind-2")
            .dependsOn(SNEAKY_THROWS)),
          java(
            """
              import java.io.IOException;
              import com.fasterxml.jackson.databind.ObjectMapper;
              import lombok.SneakyThrows;

              class Test {
                  ObjectMapper objectMapper = new ObjectMapper();

                  @SneakyThrows(IOException.class)
                  @Deprecated
                  String read(String json) {
                      return objectMapper.readValue(json, String.class);
                  }
              }
              """,
            """
              import com.fasterxml.jackson.databind.ObjectMapper;

              class Test {
                  ObjectMapper objectMapper = new ObjectMapper();

                  @Deprecated
                  String read(String json) {
                      return objectMapper.readValue(json, String.class);
                  }
              }
              """
          )
        );
    }

    @Nested
    class NoChange {

        @Test
        void noChangeWhenNoJacksonCallInTry() {
            rewriteRun(
              java(
                """
                  import java.io.IOException;
                  import java.io.FileInputStream;

                  class Test {
                      void readFile() {
                          try {
                              new FileInputStream("test.txt").read();
                          } catch (IOException e) {
                              throw new RuntimeException(e);
                          }
                      }
                  }
                  """
              )
            );
        }

        @Test
        void noChangeWhenCatchingException() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.ObjectMapper;

                  class Test {
                      void deserialize(byte[] data) {
                          ObjectMapper mapper = new ObjectMapper();
                          try {
                              mapper.readValue(data, String.class);
                          } catch (Exception e) {
                              throw new RuntimeException(e);
                          }
                      }
                  }
                  """
              )
            );
        }

        @Test
        void noChangeWhenAlreadyCatchingJacksonException() {
            rewriteRun(
              java(
                """
                  import tools.jackson.core.JacksonException;
                  import com.fasterxml.jackson.databind.ObjectMapper;

                  class Test {
                      void deserialize(byte[] data) {
                          ObjectMapper mapper = new ObjectMapper();
                          try {
                              mapper.readValue(data, String.class);
                          } catch (JacksonException e) {
                              throw new RuntimeException(e);
                          }
                      }
                  }
                  """
              )
            );
        }

        @Test
        void noChangeWhenMixedIOAndAlreadyCatchingJacksonException() {
            rewriteRun(
              java(
                """
                  import java.io.IOException;
                  import java.io.FileInputStream;
                  import com.fasterxml.jackson.databind.ObjectMapper;
                  import tools.jackson.core.JacksonException;

                  class Test {
                      void readAndDeserialize() {
                          ObjectMapper mapper = new ObjectMapper();
                          try {
                              byte[] data = new FileInputStream("data.json").readAllBytes();
                              mapper.readValue(data, String.class);
                          } catch (JacksonException e) {
                              throw new RuntimeException("Jackson error", e);
                          } catch (IOException e) {
                              throw new RuntimeException("IO error", e);
                          }
                      }
                  }
                  """
              )
            );
        }

        @Test
        void noChangeWhenMixedIOSourcesAndCaughtExceptionPassedOnAsIOException() {
            rewriteRun(
              java(
                """
                  import java.io.FileInputStream;
                  import java.io.IOException;
                  import java.io.UncheckedIOException;
                  import com.fasterxml.jackson.databind.ObjectMapper;

                  class Test {
                      void readAndDeserialize() {
                          ObjectMapper mapper = new ObjectMapper();
                          try {
                              byte[] data = new FileInputStream("data.json").readAllBytes();
                              mapper.readValue(data, String.class);
                          } catch (IOException e) {
                              throw new UncheckedIOException("Failed to read", e);
                          }
                      }
                  }
                  """
              )
            );
        }

        @Test
        void keepSneakyThrowsOfIOExceptionWithOtherIOSources() {
            rewriteRun(
              spec -> spec.parser(JavaParser.fromJavaVersion()
                .classpathFromResources(new InMemoryExecutionContext(), "jackson-core-2", "jackson-databind-2")
                .dependsOn(SNEAKY_THROWS)),
              java(
                """
                  import java.io.IOException;
                  import java.nio.file.Files;
                  import java.nio.file.Path;
                  import com.fasterxml.jackson.databind.ObjectMapper;
                  import lombok.SneakyThrows;

                  class Test {
                      ObjectMapper objectMapper = new ObjectMapper();

                      @SneakyThrows(IOException.class)
                      String read(Path path) {
                          return objectMapper.readValue(Files.readString(path), String.class);
                      }

                      @SneakyThrows
                      String readAny(String json) {
                          return objectMapper.readValue(json, String.class);
                      }
                  }
                  """
              )
            );
        }
    }
}
