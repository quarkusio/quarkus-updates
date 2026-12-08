package io.quarkus.updates.core.quarkus40.jackson;

import static org.openrewrite.java.Assertions.java;

import java.net.URI;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.config.Environment;
import org.openrewrite.config.YamlResourceLoader;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;
import org.openrewrite.test.TypeValidation;

/**
 * The Quarkus additions and the recipes copied from rewrite-jackson, working together as wired in
 * {@code quarkus-updates/core/4.0.alpha1.yaml}.
 */
class Jackson3MigrationTest implements RewriteTest {

    private static final String RECIPES = "quarkus-updates/core/4.0.alpha1.yaml";

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(Environment.builder()
                .scanRuntimeClasspath()
                .load(new YamlResourceLoader(getClass().getClassLoader().getResourceAsStream(RECIPES),
                        URI.create("rewrite.yml"), new Properties()))
                .build()
                .activateRecipes("io.quarkus.updates.core.quarkus40.Jackson3Migration"))
                .parser(JavaParser.fromJavaVersion()
                        .classpathFromResources(new InMemoryExecutionContext(),
                                "jackson-annotations-2", "jackson-core-2", "jackson-databind-2")
                        .dependsOn(MigrateObjectMapperCustomizerTest.OBJECT_MAPPER_CUSTOMIZER))
                // the result is Jackson 3 code, when the parser only knows about Jackson 2
                .typeValidationOptions(TypeValidation.none());
    }

    @Test
    void objectMapperCustomizer() {
        //language=java
        rewriteRun(java(
                """
                package org.acme;

                import com.fasterxml.jackson.annotation.JsonInclude;
                import com.fasterxml.jackson.databind.MapperFeature;
                import com.fasterxml.jackson.databind.ObjectMapper;
                import com.fasterxml.jackson.databind.SerializationFeature;
                import com.fasterxml.jackson.databind.module.SimpleModule;
                import io.quarkus.jackson.ObjectMapperCustomizer;

                public class MyCustomizer implements ObjectMapperCustomizer {

                    @Override
                    public void customize(ObjectMapper objectMapper) {
                        objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
                        objectMapper.enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS);
                        objectMapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
                        objectMapper.registerModule(new SimpleModule());
                    }
                }
                """,
                """
                package org.acme;

                import com.fasterxml.jackson.annotation.JsonInclude;
                import tools.jackson.databind.MapperFeature;
                import tools.jackson.databind.SerializationFeature;
                import tools.jackson.databind.json.JsonMapper;
                import tools.jackson.databind.module.SimpleModule;
                import io.quarkus.jackson.JsonMapperBuilderCustomizer;

                public class MyCustomizer implements JsonMapperBuilderCustomizer {

                    @Override
                    public void customize(JsonMapper.Builder builder) {
                        builder.enable(SerializationFeature.INDENT_OUTPUT);
                        builder.enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS);
                        builder.changeDefaultPropertyInclusion(incl -> incl.withContentInclusion(JsonInclude.Include.NON_NULL).withValueInclusion(JsonInclude.Include.NON_NULL));
                        builder.addModule(new SimpleModule());
                    }
                }
                """));
    }

    @Test
    void writerWithPrettyPrinter() {
        //language=java
        rewriteRun(java(
                """
                package org.acme;

                import com.fasterxml.jackson.core.JsonProcessingException;
                import com.fasterxml.jackson.core.PrettyPrinter;
                import com.fasterxml.jackson.databind.ObjectMapper;

                public class Printer {

                    String print(ObjectMapper mapper, PrettyPrinter prettyPrinter, Object value) throws JsonProcessingException {
                        return mapper.writer(prettyPrinter).writeValueAsString(value);
                    }
                }
                """,
                """
                package org.acme;

                import tools.jackson.core.PrettyPrinter;
                import tools.jackson.databind.ObjectMapper;

                public class Printer {

                    String print(ObjectMapper mapper, PrettyPrinter prettyPrinter, Object value) {
                        return mapper.writer().with(prettyPrinter).writeValueAsString(value);
                    }
                }
                """));
    }

    @Test
    void noSecondJsonCreatorOnEnumWithFactoryMethod() {
        //language=java
        rewriteRun(java(
                """
                package org.acme;

                import com.fasterxml.jackson.annotation.JsonCreator;
                import com.fasterxml.jackson.annotation.JsonValue;

                public enum Status {

                    ACTIVE("active"),
                    DISABLED("disabled");

                    private final String code;

                    Status(String code) {
                        this.code = code;
                    }

                    @JsonValue
                    public String getCode() {
                        return code;
                    }

                    @JsonCreator
                    public static Status fromCode(String code) {
                        for (Status status : values()) {
                            if (status.code.equals(code)) {
                                return status;
                            }
                        }
                        throw new IllegalArgumentException(code);
                    }
                }
                """));
    }
}
