package io.quarkus.updates.core.quarkus40.jackson;

import static org.openrewrite.java.Assertions.java;

import org.junit.jupiter.api.Test;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;
import org.openrewrite.test.TypeValidation;

class MigrateObjectMapperCustomizerTest implements RewriteTest {

    //language=java
    static final String OBJECT_MAPPER_CUSTOMIZER = """
            package io.quarkus.jackson;

            import com.fasterxml.jackson.databind.ObjectMapper;

            public interface ObjectMapperCustomizer extends Comparable<ObjectMapperCustomizer> {
                int DEFAULT_PRIORITY = 0;

                void customize(ObjectMapper objectMapper);

                default int priority() {
                    return DEFAULT_PRIORITY;
                }

                default int compareTo(ObjectMapperCustomizer o) {
                    return Integer.compare(o.priority(), priority());
                }
            }
            """;

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(new MigrateObjectMapperCustomizer())
                .parser(JavaParser.fromJavaVersion()
                        .classpathFromResources(new InMemoryExecutionContext(),
                                "jackson-annotations-2", "jackson-core-2", "jackson-databind-2")
                        .dependsOn(OBJECT_MAPPER_CUSTOMIZER))
                // io.quarkus.jackson.JsonMapperBuilderCustomizer does not exist on the Jackson 2 side
                .typeValidationOptions(TypeValidation.builder().identifiers(false).build());
    }

    @Test
    void configurationMovedToBuilder() {
        //language=java
        rewriteRun(java(
                """
                package org.acme;

                import com.fasterxml.jackson.databind.DeserializationFeature;
                import com.fasterxml.jackson.databind.ObjectMapper;
                import com.fasterxml.jackson.databind.SerializationFeature;
                import com.fasterxml.jackson.databind.module.SimpleModule;
                import io.quarkus.jackson.ObjectMapperCustomizer;

                public class MyCustomizer implements ObjectMapperCustomizer {

                    @Override
                    public void customize(ObjectMapper objectMapper) {
                        // keep me
                        objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
                        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                                .disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
                        objectMapper.registerModule(new SimpleModule());
                    }

                    @Override
                    public int priority() {
                        return ObjectMapperCustomizer.DEFAULT_PRIORITY + 1;
                    }
                }
                """,
                """
                package org.acme;

                import com.fasterxml.jackson.databind.DeserializationFeature;
                import com.fasterxml.jackson.databind.SerializationFeature;
                import com.fasterxml.jackson.databind.json.JsonMapper;
                import com.fasterxml.jackson.databind.module.SimpleModule;
                import io.quarkus.jackson.JsonMapperBuilderCustomizer;

                public class MyCustomizer implements JsonMapperBuilderCustomizer {

                    @Override
                    public void customize(JsonMapper.Builder builder) {
                        // keep me
                        builder.enable(SerializationFeature.INDENT_OUTPUT);
                        builder.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                                .disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
                        builder.addModule(new SimpleModule());
                    }

                    @Override
                    public int priority() {
                        return JsonMapperBuilderCustomizer.DEFAULT_PRIORITY + 1;
                    }
                }
                """));
    }

    @Test
    void lambdaAndInjectionPoint() {
        //language=java
        rewriteRun(java(
                """
                package org.acme;

                import java.util.List;

                import com.fasterxml.jackson.databind.ObjectMapper;
                import com.fasterxml.jackson.databind.SerializationFeature;
                import io.quarkus.jackson.ObjectMapperCustomizer;

                public class Customizers {

                    List<ObjectMapperCustomizer> customizers;

                    ObjectMapperCustomizer indent() {
                        return mapper -> mapper.enable(SerializationFeature.INDENT_OUTPUT);
                    }

                    ObjectMapperCustomizer typed() {
                        return (ObjectMapper mapper) -> {
                            mapper.findAndRegisterModules();
                        };
                    }
                }
                """,
                """
                package org.acme;

                import java.util.List;

                import com.fasterxml.jackson.databind.SerializationFeature;
                import com.fasterxml.jackson.databind.json.JsonMapper;
                import io.quarkus.jackson.JsonMapperBuilderCustomizer;

                public class Customizers {

                    List<JsonMapperBuilderCustomizer> customizers;

                    JsonMapperBuilderCustomizer indent() {
                        return builder -> builder.enable(SerializationFeature.INDENT_OUTPUT);
                    }

                    JsonMapperBuilderCustomizer typed() {
                        return (JsonMapper.Builder builder) -> {
                            builder.findAndAddModules();
                        };
                    }
                }
                """));
    }

    @Test
    void whatCannotBeMovedIsFlagged() {
        //language=java
        rewriteRun(java(
                """
                package org.acme;

                import com.fasterxml.jackson.databind.ObjectMapper;
                import com.fasterxml.jackson.databind.SerializationFeature;
                import io.quarkus.jackson.ObjectMapperCustomizer;

                public class MyCustomizer implements ObjectMapperCustomizer {

                    @Override
                    public void customize(ObjectMapper mapper) {
                        mapper.enable(SerializationFeature.INDENT_OUTPUT);
                        mapper.setConfig(mapper.getSerializationConfig());
                        register(mapper);
                        ObjectMapper configured = mapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
                    }

                    private void register(ObjectMapper mapper) {
                        mapper.findAndRegisterModules();
                    }
                }
                """,
                """
                package org.acme;

                import com.fasterxml.jackson.databind.ObjectMapper;
                import com.fasterxml.jackson.databind.SerializationFeature;
                import com.fasterxml.jackson.databind.json.JsonMapper;
                import io.quarkus.jackson.JsonMapperBuilderCustomizer;

                public class MyCustomizer implements JsonMapperBuilderCustomizer {

                    @Override
                    public void customize(JsonMapper.Builder builder) {
                        builder.enable(SerializationFeature.INDENT_OUTPUT);
                        // TODO ObjectMapper.setConfig() has no equivalent on the JsonMapper.Builder that a JsonMapperBuilderCustomizer customizes: migrate this call manually.
                        builder.setConfig(builder.getSerializationConfig());
                        // TODO a JsonMapperBuilderCustomizer customizes the JsonMapper.Builder, the mapper is not available: migrate this usage manually.
                        register(builder);
                        // TODO disable() returns the JsonMapper.Builder, where disable() returned the ObjectMapper: migrate this usage manually.
                        ObjectMapper configured = builder.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
                    }

                    private void register(ObjectMapper mapper) {
                        mapper.findAndRegisterModules();
                    }
                }
                """));
    }

    @Test
    void parameterNameKeptWhenBuilderIsTaken() {
        //language=java
        rewriteRun(java(
                """
                package org.acme;

                import com.fasterxml.jackson.databind.ObjectMapper;
                import com.fasterxml.jackson.databind.SerializationFeature;
                import io.quarkus.jackson.ObjectMapperCustomizer;

                public class MyCustomizer implements ObjectMapperCustomizer {

                    private final StringBuilder builder = new StringBuilder();

                    @Override
                    public void customize(ObjectMapper mapper) {
                        mapper.enable(SerializationFeature.INDENT_OUTPUT);
                    }
                }
                """,
                """
                package org.acme;

                import com.fasterxml.jackson.databind.SerializationFeature;
                import com.fasterxml.jackson.databind.json.JsonMapper;
                import io.quarkus.jackson.JsonMapperBuilderCustomizer;

                public class MyCustomizer implements JsonMapperBuilderCustomizer {

                    private final StringBuilder builder = new StringBuilder();

                    @Override
                    public void customize(JsonMapper.Builder mapper) {
                        mapper.enable(SerializationFeature.INDENT_OUTPUT);
                    }
                }
                """));
    }

    @Test
    void otherCustomizeMethodsUntouched() {
        //language=java
        rewriteRun(java(
                """
                package org.acme;

                import com.fasterxml.jackson.databind.ObjectMapper;
                import com.fasterxml.jackson.databind.SerializationFeature;

                public class NotACustomizer {

                    public void customize(ObjectMapper mapper) {
                        mapper.enable(SerializationFeature.INDENT_OUTPUT);
                    }
                }
                """));
    }
}
