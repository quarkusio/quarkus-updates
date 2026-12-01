package io.quarkus.updates.core.quarkus40;

import org.openrewrite.ExecutionContext;
import org.openrewrite.Recipe;
import org.openrewrite.TreeVisitor;
import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.JavaParser;
import org.openrewrite.java.JavaTemplate;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.TypeUtils;

import lombok.EqualsAndHashCode;
import lombok.Value;

/**
 * Replaces {@code @Any} on injection points of the SmallRye Reactive Messaging in-memory connector with
 * {@code @Connector("smallrye-testing")}. Must run before the {@code InMemoryConnector} type is renamed.
 */
@Value
@EqualsAndHashCode(callSuper = false)
public class ReplaceAnyWithConnectorQualifier extends Recipe {

    private static final String IN_MEMORY_CONNECTOR = "io.smallrye.reactive.messaging.memory.InMemoryConnector";
    private static final String ANY = "jakarta.enterprise.inject.Any";
    private static final String CONNECTOR = "org.eclipse.microprofile.reactive.messaging.spi.Connector";

    @Override
    public String getDisplayName() {
        return "Replace `@Any` with `@Connector(\"smallrye-testing\")` on `InMemoryConnector` injection points";
    }

    @Override
    public String getDescription() {
        return "With SmallRye Reactive Messaging 5, injecting the in-memory connector with `@Any` is ambiguous. "
                + "The testing connector must be injected with the `@Connector(\"smallrye-testing\")` qualifier.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return new JavaIsoVisitor<ExecutionContext>() {

            // Stub the qualifier rather than relying on the runtime classpath, which for the rewrite
            // Maven/Gradle plugins is the plugin's classpath and not the project's.
            private final JavaTemplate connectorTemplate = JavaTemplate.builder("@Connector(\"smallrye-testing\")")
                    .imports(CONNECTOR)
                    .javaParser(JavaParser.fromJavaVersion().dependsOn(
                            "package org.eclipse.microprofile.reactive.messaging.spi;\n"
                                    + "import java.lang.annotation.*;\n"
                                    + "@Retention(RetentionPolicy.RUNTIME)\n"
                                    + "public @interface Connector { String value(); }"))
                    .build();

            @Override
            public J.Annotation visitAnnotation(J.Annotation annotation, ExecutionContext ctx) {
                J.Annotation a = super.visitAnnotation(annotation, ctx);
                if (!TypeUtils.isOfClassType(a.getType(), ANY)) {
                    return a;
                }
                J.VariableDeclarations parent = getCursor().getParentTreeCursor().getValue() instanceof J.VariableDeclarations
                        ? getCursor().getParentTreeCursor().getValue()
                        : null;
                if (parent == null || parent.getTypeExpression() == null
                        || !TypeUtils.isOfClassType(parent.getTypeExpression().getType(), IN_MEMORY_CONNECTOR)) {
                    return a;
                }
                maybeRemoveImport(ANY);
                maybeAddImport(CONNECTOR);
                return connectorTemplate.apply(getCursor(), a.getCoordinates().replace());
            }
        };
    }
}
