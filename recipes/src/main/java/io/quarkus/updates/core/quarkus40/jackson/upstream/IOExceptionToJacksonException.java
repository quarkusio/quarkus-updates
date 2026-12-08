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

import lombok.Getter;
import org.jspecify.annotations.Nullable;
import org.openrewrite.*;
import org.openrewrite.internal.ListUtils;
import org.openrewrite.java.AnnotationMatcher;
import org.openrewrite.java.ChangeType;
import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.JavaTemplate;
import org.openrewrite.java.JavaVisitor;
import org.openrewrite.java.MethodMatcher;
import org.openrewrite.java.RemoveAnnotationVisitor;
import org.openrewrite.java.search.FindMethods;
import org.openrewrite.java.search.UsesMethod;
import org.openrewrite.java.tree.*;
import org.openrewrite.marker.Markers;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static java.util.Collections.emptySet;
import static java.util.Collections.singleton;
import static java.util.Objects.requireNonNull;

@Getter
public class IOExceptionToJacksonException extends Recipe {

    private static final String IO_EXCEPTION = "java.io.IOException";
    private static final String JACKSON_EXCEPTION = "tools.jackson.core.JacksonException";

    private static final String OBJECT_MAPPER_PATTERN = "com.fasterxml.jackson.databind.ObjectMapper *(..)";
    private static final String OBJECT_READER_PATTERN = "com.fasterxml.jackson.databind.ObjectReader *(..)";
    private static final String OBJECT_WRITER_PATTERN = "com.fasterxml.jackson.databind.ObjectWriter *(..)";

    private static final MethodMatcher OBJECT_MAPPER_MATCHER = new MethodMatcher(OBJECT_MAPPER_PATTERN, true);
    private static final MethodMatcher OBJECT_READER_MATCHER = new MethodMatcher(OBJECT_READER_PATTERN, true);
    private static final MethodMatcher OBJECT_WRITER_MATCHER = new MethodMatcher(OBJECT_WRITER_PATTERN, true);

    final String displayName = "Replace `IOException` with `JacksonException` in catch clauses";

    final String description = "In Jackson 3, `ObjectMapper` and related classes no longer throw `IOException`. " +
            "This recipe replaces `catch (IOException e)` with `catch (JacksonException e)` " +
            "when the try block contains Jackson API calls. When the try block also contains " +
            "non-Jackson code that throws `IOException`, such as the implicit `close()` of a try-with-resources resource, " +
            "the catch is changed to a multi-catch " +
            "`catch (JacksonException | IOException e)`. Where the caught exception is passed on as an `IOException`, " +
            "for instance to `new UncheckedIOException(e)`, it is wrapped in a `new IOException(e)`; " +
            "such catches are left alone when the try block also throws `IOException` from non-Jackson code. " +
            "Likewise, `IOException` is removed from Lombok's `@SneakyThrows` on methods whose only `IOException` source is Jackson.";

    final Set<String> tags = singleton("jackson-3");

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return Preconditions.check(
                Preconditions.or(
                        new UsesMethod<>(OBJECT_MAPPER_PATTERN),
                        new UsesMethod<>(OBJECT_READER_PATTERN),
                        new UsesMethod<>(OBJECT_WRITER_PATTERN)
                ),
                new JavaIsoVisitor<ExecutionContext>() {
                    @Override
                    public J.Try visitTry(J.Try tryStatement, ExecutionContext ctx) {
                        J.Try try_ = super.visitTry(tryStatement, ctx);
                        if (FindMethods.find(try_, OBJECT_MAPPER_PATTERN).isEmpty() &&
                                FindMethods.find(try_, OBJECT_READER_PATTERN).isEmpty() &&
                                FindMethods.find(try_, OBJECT_WRITER_PATTERN).isEmpty()) {
                            return try_;
                        }
                        if (hasNonJacksonIOExceptionSource(try_)) {
                            return addJacksonExceptionCatch(try_, ctx);
                        }
                        return try_.withCatches(ListUtils.map(try_.getCatches(), catch_ -> {
                            if (catchesIOException(catch_)) {
                                Set<UUID> usesRequiringIOException = usesRequiringIOException(catch_);
                                maybeAddImport(JACKSON_EXCEPTION);
                                J.Try.Catch changed = (J.Try.Catch) new ChangeType(IO_EXCEPTION, JACKSON_EXCEPTION, true)
                                        .getVisitor().visitNonNull(catch_, ctx, getCursor().getParentOrThrow());
                                if (usesRequiringIOException.isEmpty()) {
                                    maybeRemoveImport(IO_EXCEPTION);
                                    return changed;
                                }
                                return wrapInIOException(changed, usesRequiringIOException, ctx);
                            }
                            return catch_;
                        }));
                    }

                    @Override
                    public J.MethodDeclaration visitMethodDeclaration(J.MethodDeclaration method, ExecutionContext ctx) {
                        J.MethodDeclaration md = super.visitMethodDeclaration(method, ctx);
                        J.Block body = md.getBody();
                        if (body == null ||
                                md.getLeadingAnnotations().stream().noneMatch(IOExceptionToJacksonException::sneakilyThrowsIOException) ||
                                FindMethods.find(body, OBJECT_MAPPER_PATTERN).isEmpty() &&
                                        FindMethods.find(body, OBJECT_READER_PATTERN).isEmpty() &&
                                        FindMethods.find(body, OBJECT_WRITER_PATTERN).isEmpty() ||
                                bodyHasNonJacksonIOExceptionSource(body)) {
                            return md;
                        }
                        // Lombok wraps the body in a catch of the listed exceptions, which no longer compiles
                        // once the Jackson calls are the only source of IOException left in it
                        md = md.withLeadingAnnotations(ListUtils.map(md.getLeadingAnnotations(), a -> {
                            Expression value = sneakilyThrowsIOException(a) ? sneakyThrowsValue(a) : null;
                            if (!(value instanceof J.NewArray)) {
                                return a;
                            }
                            J.NewArray array = (J.NewArray) value;
                            List<Expression> initializer = requireNonNull(array.getInitializer());
                            List<Expression> remaining = ListUtils.filter(initializer, e -> !isIOExceptionClassLiteral(e));
                            if (remaining.isEmpty()) {
                                return a;
                            }
                            J.NewArray newArray = array.withInitializer(
                                    ListUtils.mapFirst(remaining, e -> e.withPrefix(initializer.get(0).getPrefix())));
                            return a.withArguments(ListUtils.map(a.getArguments(), arg -> arg instanceof J.Assignment ?
                                    ((J.Assignment) arg).withAssignment(newArray) : newArray));
                        }));
                        maybeRemoveImport(IO_EXCEPTION);
                        if (md.getLeadingAnnotations().stream().noneMatch(IOExceptionToJacksonException::sneakilyThrowsIOException)) {
                            return md;
                        }
                        // Only IOException was listed: remove the annotation, leaving any in the body alone
                        J.MethodDeclaration removed = (J.MethodDeclaration) new RemoveAnnotationVisitor(SNEAKY_THROWS_MATCHER)
                                .visitNonNull(md.withBody(null), ctx, getCursor().getParentOrThrow());
                        maybeRemoveImport("lombok.SneakyThrows");
                        return removed.withBody(body);
                    }

                    private J.Try.Catch wrapInIOException(J.Try.Catch catch_, Set<UUID> uses, ExecutionContext ctx) {
                        maybeAddImport(IO_EXCEPTION);
                        return (J.Try.Catch) new JavaVisitor<ExecutionContext>() {
                            @Override
                            public J visitIdentifier(J.Identifier ident, ExecutionContext ctx) {
                                if (!uses.contains(ident.getId())) {
                                    return ident;
                                }
                                return JavaTemplate.builder("new IOException(#{any(java.lang.Throwable)})")
                                        .imports(IO_EXCEPTION)
                                        .build()
                                        .apply(getCursor(), ident.getCoordinates().replace(), ident);
                            }
                        }.visitNonNull(catch_, ctx, getCursor().getParentOrThrow());
                    }

                    private J.Try addJacksonExceptionCatch(J.Try try_, ExecutionContext ctx) {
                        List<J.Try.Catch> catches = try_.getCatches();
                        if (catches.stream().anyMatch(IOExceptionToJacksonException::catchesJacksonException)) {
                            return try_;
                        }
                        return try_.withCatches(ListUtils.map(catches, catch_ -> {
                            if (!catchesIOException(catch_) || !usesRequiringIOException(catch_).isEmpty()) {
                                return catch_;
                            }
                            J.Try.Catch jacksonCatch = (J.Try.Catch) new ChangeType(IO_EXCEPTION, JACKSON_EXCEPTION, true)
                                    .getVisitor().visitNonNull(catch_, ctx, getCursor().getParentOrThrow());
                            J.VariableDeclarations ioParam = catch_.getParameter().getTree();

                            if (ioParam.getTypeExpression() instanceof J.MultiCatch) {
                                // Insert JacksonException before IOException in existing multi-catch
                                J.MultiCatch origMultiCatch = (J.MultiCatch) ioParam.getTypeExpression();
                                J.MultiCatch changedMultiCatch = (J.MultiCatch) jacksonCatch.getParameter().getTree().getTypeExpression();
                                NameTree jacksonAlt = null;
                                for (JRightPadded<NameTree> rp : changedMultiCatch.getPadding().getAlternatives()) {
                                    if (TypeUtils.isOfClassType(rp.getElement().getType(), JACKSON_EXCEPTION)) {
                                        jacksonAlt = rp.getElement();
                                        break;
                                    }
                                }
                                if (jacksonAlt == null) {
                                    return catch_;
                                }
                                NameTree finalJacksonAlt = jacksonAlt;
                                List<JRightPadded<NameTree>> newAlts = new ArrayList<>();
                                for (JRightPadded<NameTree> rp : origMultiCatch.getPadding().getAlternatives()) {
                                    if (TypeUtils.isOfClassType(rp.getElement().getType(), IO_EXCEPTION)) {
                                        newAlts.add(JRightPadded.build((NameTree) ((J) finalJacksonAlt.withId(Tree.randomId())).withPrefix(Space.SINGLE_SPACE)).withAfter(Space.SINGLE_SPACE));
                                    }
                                    newAlts.add(rp);
                                }
                                maybeAddImport(JACKSON_EXCEPTION);
                                return catch_.withParameter(catch_.getParameter().withTree(
                                        ioParam.withTypeExpression(origMultiCatch.getPadding().withAlternatives(newAlts))));
                            }

                            // Single type: create new multi-catch with JacksonException | IOException
                            NameTree jacksonType = jacksonCatch.getParameter().getTree().getTypeExpression();
                            J.MultiCatch multiCatch = new J.MultiCatch(
                                    Tree.randomId(),
                                    jacksonType.getPrefix(),
                                    Markers.EMPTY,
                                    Arrays.asList(
                                            JRightPadded.build((NameTree) jacksonType.withPrefix(Space.EMPTY)).withAfter(Space.SINGLE_SPACE),
                                            JRightPadded.build(ioParam.getTypeExpression().withPrefix(Space.SINGLE_SPACE))
                                    )
                            );
                            maybeAddImport(JACKSON_EXCEPTION);
                            return catch_.withParameter(catch_.getParameter().withTree(ioParam.withTypeExpression(multiCatch)));
                        }));
                    }
                }
        );
    }

    private static final AnnotationMatcher SNEAKY_THROWS_MATCHER = new AnnotationMatcher("@lombok.SneakyThrows");

    private static @Nullable Expression sneakyThrowsValue(J.Annotation annotation) {
        if (annotation.getArguments() == null || annotation.getArguments().size() != 1) {
            return null;
        }
        Expression arg = annotation.getArguments().get(0);
        if (arg instanceof J.Assignment) {
            J.Assignment assignment = (J.Assignment) arg;
            if (!(assignment.getVariable() instanceof J.Identifier) ||
                    !"value".equals(((J.Identifier) assignment.getVariable()).getSimpleName())) {
                return null;
            }
            return assignment.getAssignment();
        }
        return arg;
    }

    /**
     * Whether this is a Lombok {@code @SneakyThrows} that lists {@code IOException.class} among the exceptions it
     * sneakily throws. A bare {@code @SneakyThrows} means {@code Throwable}, which still compiles, so it does not count.
     */
    private static boolean sneakilyThrowsIOException(J.Annotation annotation) {
        if (!SNEAKY_THROWS_MATCHER.matches(annotation)) {
            return false;
        }
        Expression value = sneakyThrowsValue(annotation);
        if (value instanceof J.NewArray) {
            List<Expression> initializer = ((J.NewArray) value).getInitializer();
            return initializer != null && initializer.stream().anyMatch(IOExceptionToJacksonException::isIOExceptionClassLiteral);
        }
        return value != null && isIOExceptionClassLiteral(value);
    }

    private static boolean isIOExceptionClassLiteral(Expression e) {
        return e instanceof J.FieldAccess &&
                "class".equals(((J.FieldAccess) e).getSimpleName()) &&
                TypeUtils.isOfClassType(((J.FieldAccess) e).getTarget().getType(), IO_EXCEPTION);
    }

    private static boolean catchesIOException(J.Try.Catch catch_) {
        J.VariableDeclarations param = catch_.getParameter().getTree();
        if (param.getTypeExpression() instanceof J.MultiCatch) {
            return ((J.MultiCatch) param.getTypeExpression()).getAlternatives().stream()
                    .anyMatch(alt -> TypeUtils.isOfClassType(alt.getType(), IO_EXCEPTION));
        }
        return TypeUtils.isOfClassType(catch_.getParameter().getType(), IO_EXCEPTION);
    }

    private static Set<UUID> usesRequiringIOException(J.Try.Catch catch_) {
        J.VariableDeclarations param = catch_.getParameter().getTree();
        if (param.getVariables().size() != 1) {
            return emptySet();
        }
        JavaType.Variable caught = param.getVariables().get(0).getVariableType();
        if (caught == null) {
            return emptySet();
        }
        return new JavaIsoVisitor<Set<UUID>>() {
            @Override
            public J.Identifier visitIdentifier(J.Identifier ident, Set<UUID> uses) {
                if (TypeUtils.isOfType(caught, ident.getFieldType()) && requiresIOException(getCursor().getParentTreeCursor().getValue(), ident)) {
                    uses.add(ident.getId());
                }
                return ident;
            }

            private boolean requiresIOException(Object parent, J.Identifier ident) {
                if (parent instanceof MethodCall) {
                    MethodCall call = (MethodCall) parent;
                    JavaType.Method methodType = call.getMethodType();
                    int index = call.getArguments().indexOf(ident);
                    if (methodType == null || index < 0 || methodType.getParameterTypes().isEmpty()) {
                        return false;
                    }
                    List<JavaType> parameterTypes = methodType.getParameterTypes();
                    return TypeUtils.isAssignableTo(IO_EXCEPTION, parameterTypes.get(Math.min(index, parameterTypes.size() - 1)));
                }
                if (parent instanceof J.VariableDeclarations.NamedVariable) {
                    J.VariableDeclarations.NamedVariable variable = (J.VariableDeclarations.NamedVariable) parent;
                    return variable.getInitializer() == ident && TypeUtils.isAssignableTo(IO_EXCEPTION, variable.getType());
                }
                if (parent instanceof J.Assignment) {
                    J.Assignment assignment = (J.Assignment) parent;
                    return assignment.getAssignment() == ident && TypeUtils.isAssignableTo(IO_EXCEPTION, assignment.getVariable().getType());
                }
                return false;
            }
        }.reduce(catch_.getBody(), new HashSet<>());
    }

    private static boolean catchesJacksonException(J.Try.Catch catch_) {
        J.VariableDeclarations param = catch_.getParameter().getTree();
        if (param.getTypeExpression() instanceof J.MultiCatch) {
            return ((J.MultiCatch) param.getTypeExpression()).getAlternatives().stream()
                    .anyMatch(alt -> TypeUtils.isAssignableTo(JACKSON_EXCEPTION, alt.getType()));
        }
        return TypeUtils.isAssignableTo(JACKSON_EXCEPTION, catch_.getParameter().getType());
    }

    private static JavaIsoVisitor<AtomicBoolean> nonJacksonIOExceptionSourceFinder() {
        return new JavaIsoVisitor<AtomicBoolean>() {
            @Override
            public J.MethodInvocation visitMethodInvocation(J.MethodInvocation method, AtomicBoolean result) {
                if (result.get()) {
                    return method;
                }
                if (!OBJECT_MAPPER_MATCHER.matches(method) &&
                        !OBJECT_READER_MATCHER.matches(method) &&
                        !OBJECT_WRITER_MATCHER.matches(method)) {
                    JavaType.Method methodType = method.getMethodType();
                    if (methodType != null &&
                            methodType.getThrownExceptions().stream()
                                    .anyMatch(te -> TypeUtils.isAssignableTo(IO_EXCEPTION, te))) {
                        result.set(true);
                        return method;
                    }
                }
                // The select and arguments may throw IOException themselves
                return super.visitMethodInvocation(method, result);
            }

            @Override
            public J.NewClass visitNewClass(J.NewClass newClass, AtomicBoolean result) {
                if (result.get()) {
                    return newClass;
                }
                JavaType.Method methodType = newClass.getMethodType();
                if (methodType != null &&
                        methodType.getThrownExceptions().stream()
                                .anyMatch(te -> TypeUtils.isAssignableTo(IO_EXCEPTION, te))) {
                    result.set(true);
                    return newClass;
                }
                return super.visitNewClass(newClass, result);
            }

            @Override
            public J.Throw visitThrow(J.Throw thrown, AtomicBoolean result) {
                if (result.get()) {
                    return thrown;
                }
                JavaType type = thrown.getException().getType();
                if (type != null && TypeUtils.isAssignableTo(IO_EXCEPTION, type)) {
                    result.set(true);
                    return thrown;
                }
                return super.visitThrow(thrown, result);
            }
        };
    }

    private static boolean bodyHasNonJacksonIOExceptionSource(J.Block body) {
        return nonJacksonIOExceptionSourceFinder().reduce(body, new AtomicBoolean(false)).get();
    }

    private static boolean hasNonJacksonIOExceptionSource(J.Try try_) {
        JavaIsoVisitor<AtomicBoolean> visitor = nonJacksonIOExceptionSourceFinder();
        AtomicBoolean result = new AtomicBoolean(false);
        if (try_.getResources() != null) {
            for (J.Try.Resource resource : try_.getResources()) {
                // The implicit close() of a resource may throw IOException, as can its initializer
                if (closeThrowsIOException(resource) || visitor.reduce(resource, result).get()) {
                    return true;
                }
            }
        }
        return visitor.reduce(try_.getBody(), result).get();
    }

    private static boolean closeThrowsIOException(J.Try.Resource resource) {
        TypedTree variableDeclarations = resource.getVariableDeclarations();
        JavaType.FullyQualified type = TypeUtils.asFullyQualified(variableDeclarations instanceof J.VariableDeclarations ?
                ((J.VariableDeclarations) variableDeclarations).getVariables().get(0).getType() :
                variableDeclarations.getType());
        if (type == null) {
            return false;
        }
        JavaType.Method close = findClose(type, new HashSet<>());
        if (close == null) {
            return TypeUtils.isAssignableTo("java.io.Closeable", type);
        }
        return close.getThrownExceptions().stream().anyMatch(te -> TypeUtils.isAssignableTo(IO_EXCEPTION, te));
    }

    private static JavaType.@Nullable Method findClose(JavaType.@Nullable FullyQualified type, Set<String> seen) {
        if (type == null || !seen.add(type.getFullyQualifiedName())) {
            return null;
        }
        for (JavaType.Method method : type.getMethods()) {
            if ("close".equals(method.getName()) && method.getParameterTypes().isEmpty()) {
                return method;
            }
        }
        JavaType.Method close = findClose(type.getSupertype(), seen);
        if (close != null) {
            return close;
        }
        for (JavaType.FullyQualified iface : type.getInterfaces()) {
            close = findClose(iface, seen);
            if (close != null) {
                return close;
            }
        }
        return null;
    }
}
