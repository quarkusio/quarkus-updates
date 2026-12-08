package io.quarkus.updates.core.quarkus40.jackson;

import static org.openrewrite.java.Assertions.java;

import org.junit.jupiter.api.Test;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

class ReplaceObjectMapperWriterWithPrettyPrinterTest implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(new ReplaceObjectMapperWriterWithPrettyPrinter())
                .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                        "jackson-annotations-2", "jackson-core-2", "jackson-databind-2"));
    }

    @Test
    void writerWithPrettyPrinter() {
        //language=java
        rewriteRun(java(
                """
                import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
                import com.fasterxml.jackson.databind.ObjectMapper;
                import com.fasterxml.jackson.databind.ObjectWriter;

                class Printer {
                    private final ObjectMapper mapper = new ObjectMapper();

                    String print(Object value) throws Exception {
                        ObjectWriter writer = mapper.writer(new DefaultPrettyPrinter());
                        return writer.writeValueAsString(value);
                    }

                    String chained(Object value, DefaultPrettyPrinter prettyPrinter) throws Exception {
                        return this.mapper.writer(prettyPrinter).writeValueAsString(value);
                    }
                }
                """,
                """
                import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
                import com.fasterxml.jackson.databind.ObjectMapper;
                import com.fasterxml.jackson.databind.ObjectWriter;

                class Printer {
                    private final ObjectMapper mapper = new ObjectMapper();

                    String print(Object value) throws Exception {
                        ObjectWriter writer = mapper.writer().with(new DefaultPrettyPrinter());
                        return writer.writeValueAsString(value);
                    }

                    String chained(Object value, DefaultPrettyPrinter prettyPrinter) throws Exception {
                        return this.mapper.writer().with(prettyPrinter).writeValueAsString(value);
                    }
                }
                """));
    }

    @Test
    void otherWritersUntouched() {
        //language=java
        rewriteRun(java(
                """
                import com.fasterxml.jackson.databind.ObjectMapper;
                import com.fasterxml.jackson.databind.ObjectWriter;
                import com.fasterxml.jackson.databind.SerializationFeature;

                class Printer {
                    ObjectWriter writer(ObjectMapper mapper) {
                        return mapper.writer(SerializationFeature.INDENT_OUTPUT);
                    }

                    ObjectWriter defaultPrettyPrinter(ObjectMapper mapper) {
                        return mapper.writerWithDefaultPrettyPrinter();
                    }
                }
                """));
    }
}
