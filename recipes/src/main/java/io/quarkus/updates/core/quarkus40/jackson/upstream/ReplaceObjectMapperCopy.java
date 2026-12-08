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

import lombok.EqualsAndHashCode;
import lombok.Value;
import org.openrewrite.Cursor;
import org.openrewrite.ExecutionContext;
import org.openrewrite.Preconditions;
import org.openrewrite.Recipe;
import org.openrewrite.TreeVisitor;
import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.JavaParser;
import org.openrewrite.java.JavaTemplate;
import org.openrewrite.java.MethodMatcher;
import org.openrewrite.java.search.UsesMethod;
import org.openrewrite.java.tree.Expression;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.JRightPadded;
import org.openrewrite.java.tree.JavaType;
import org.openrewrite.java.tree.Space;
import org.openrewrite.java.tree.TypeUtils;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static java.util.Collections.singleton;

@Value
@EqualsAndHashCode(callSuper = false)
public class ReplaceObjectMapperCopy extends Recipe {

    private static final String JACKSON_3_OBJECT_MAPPER = "tools.jackson.databind.ObjectMapper";
    private static final String JACKSON_3_MAPPER_BUILDER = "tools.jackson.databind.cfg.MapperBuilder";

    private static final MethodMatcher COPY_MATCHER =
            new MethodMatcher("com.fasterxml.jackson.databind.ObjectMapper copy()", true);

    private static final List<MethodMatcher> FEATURE_TOGGLE_MATCHERS = Arrays.asList(
            new MethodMatcher("com.fasterxml.jackson.databind.ObjectMapper enable(..)", true),
            new MethodMatcher("com.fasterxml.jackson.databind.ObjectMapper disable(..)", true),
            new MethodMatcher("com.fasterxml.jackson.databind.ObjectMapper configure(..)", true));

    String displayName = "Replace `ObjectMapper.copy()` with `rebuild().build()`";
    String description = "In Jackson 3, `ObjectMapper.copy()` was removed. Use `mapper.rebuild().build()` instead. " +
            "As the built mapper is immutable, `enable`, `disable` and `configure` calls chained directly onto " +
            "`copy()` are moved onto the builder, before `build()`.";
    Set<String> tags = singleton("jackson-3");

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return Preconditions.check(
                new UsesMethod<>(COPY_MATCHER),
                new JavaIsoVisitor<ExecutionContext>() {
                    @Override
                    public J.MethodInvocation visitMethodInvocation(J.MethodInvocation method, ExecutionContext ctx) {
                        J.MethodInvocation mi = super.visitMethodInvocation(method, ctx);
                        if (COPY_MATCHER.matches(mi) && mi.getSelect() != null) {
                            String rebuild = isSelectOfFeatureToggle(getCursor()) ? ".rebuild()" : ".rebuild().build()";
                            return JavaTemplate
                                    .builder("#{any(" + JACKSON_3_OBJECT_MAPPER + ")}" + rebuild)
                                    .javaParser(JavaParser.fromJavaVersion().classpathFromResources(ctx, "jackson-core-3", "jackson-databind-3"))
                                    .build()
                                    .apply(getCursor(), mi.getCoordinates().replace(), mi.getSelect());
                        }
                        if (mi.getSelect() == null || mi.getMethodType() == null ||
                                !isFeatureToggle(mi) || !isFeatureToggleChainOnCopy(method)) {
                            return mi;
                        }
                        JavaType builder = mi.getSelect().getType();
                        mi = mi.withMethodType(mi.getMethodType()
                                .withDeclaringType(TypeUtils.asFullyQualified(builder))
                                .withReturnType(builder));
                        if (isSelectOfFeatureToggle(getCursor())) {
                            return mi;
                        }
                        J.MethodInvocation built = JavaTemplate
                                .builder("#{any(" + JACKSON_3_MAPPER_BUILDER + ")}.build()")
                                .javaParser(JavaParser.fromJavaVersion().classpathFromResources(ctx, "jackson-core-3", "jackson-databind-3"))
                                .build()
                                .apply(getCursor(), mi.getCoordinates().replace(), mi);
                        return built.getPadding().withSelect(JRightPadded.build((Expression) mi.withPrefix(Space.EMPTY))
                                .withAfter(mi.getPadding().getSelect().getAfter()));
                    }
                }
        );
    }

    private static boolean isFeatureToggle(J.MethodInvocation mi) {
        return FEATURE_TOGGLE_MATCHERS.stream().anyMatch(matcher -> matcher.matches(mi));
    }

    private static boolean isSelectOfFeatureToggle(Cursor cursor) {
        Object parent = cursor.getParentTreeCursor().getValue();
        return parent instanceof J.MethodInvocation &&
                isFeatureToggle((J.MethodInvocation) parent) &&
                ((J.MethodInvocation) parent).getSelect() == cursor.getValue();
    }

    private static boolean isFeatureToggleChainOnCopy(J.MethodInvocation toggle) {
        Expression select = toggle.getSelect();
        while (select instanceof J.MethodInvocation && isFeatureToggle((J.MethodInvocation) select)) {
            select = ((J.MethodInvocation) select).getSelect();
        }
        return select instanceof J.MethodInvocation &&
                COPY_MATCHER.matches(select) &&
                ((J.MethodInvocation) select).getSelect() != null;
    }
}
