package io.quarkus.updates.core.quarkus40.jackson;

import org.openrewrite.ExecutionContext;
import org.openrewrite.Preconditions;
import org.openrewrite.Recipe;
import org.openrewrite.TreeVisitor;
import org.openrewrite.java.JavaParser;
import org.openrewrite.java.JavaTemplate;
import org.openrewrite.java.JavaVisitor;
import org.openrewrite.java.MethodMatcher;
import org.openrewrite.java.search.UsesMethod;
import org.openrewrite.java.tree.J;

import lombok.EqualsAndHashCode;
import lombok.Value;

/**
 * Jackson 3 removed {@code ObjectMapper.writer(PrettyPrinter)}. {@code ObjectMapper.writer().with(PrettyPrinter)}
 * is equivalent and exists in both Jackson 2 and Jackson 3.
 * <p>
 * Must run before the Jackson packages are renamed, as it matches the Jackson 2 method.
 */
@Value
@EqualsAndHashCode(callSuper = false)
public class ReplaceObjectMapperWriterWithPrettyPrinter extends Recipe {

    private static final MethodMatcher WRITER_WITH_PRETTY_PRINTER = new MethodMatcher(
            "com.fasterxml.jackson.databind.ObjectMapper writer(com.fasterxml.jackson.core.PrettyPrinter)", true);

    @Override
    public String getDisplayName() {
        return "Replace `ObjectMapper.writer(PrettyPrinter)` with `writer().with(PrettyPrinter)`";
    }

    @Override
    public String getDescription() {
        return "`ObjectMapper.writer(PrettyPrinter)` was removed in Jackson 3. "
                + "`ObjectMapper.writer().with(PrettyPrinter)` is equivalent and compiles with both Jackson 2 and 3.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return Preconditions.check(new UsesMethod<>(WRITER_WITH_PRETTY_PRINTER), new JavaVisitor<ExecutionContext>() {
            @Override
            public J visitMethodInvocation(J.MethodInvocation method, ExecutionContext ctx) {
                J.MethodInvocation mi = (J.MethodInvocation) super.visitMethodInvocation(method, ctx);
                // without a select, we are inside an ObjectMapper subclass: leave it alone
                if (mi.getSelect() == null || !WRITER_WITH_PRETTY_PRINTER.matches(mi)) {
                    return mi;
                }
                return JavaTemplate.builder("#{any(com.fasterxml.jackson.databind.ObjectMapper)}.writer()"
                        + ".with(#{any(com.fasterxml.jackson.core.PrettyPrinter)})")
                        .javaParser(JavaParser.fromJavaVersion().classpathFromResources(ctx,
                                "jackson-annotations-2", "jackson-core-2", "jackson-databind-2"))
                        .build()
                        .apply(getCursor(), mi.getCoordinates().replace(), mi.getSelect(), mi.getArguments().get(0))
                        .withPrefix(mi.getPrefix());
            }
        });
    }
}
