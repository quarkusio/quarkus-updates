package io.quarkus.updates.core.quarkus40.jackson;

import static java.util.Collections.emptyList;
import static org.openrewrite.Tree.randomId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import org.openrewrite.Cursor;
import org.openrewrite.ExecutionContext;
import org.openrewrite.Preconditions;
import org.openrewrite.Recipe;
import org.openrewrite.SourceFile;
import org.openrewrite.Tree;
import org.openrewrite.TreeVisitor;
import org.openrewrite.internal.ListUtils;
import org.openrewrite.java.ChangeType;
import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.JavaParser;
import org.openrewrite.java.JavaVisitor;
import org.openrewrite.java.search.UsesType;
import org.openrewrite.java.tree.Comment;
import org.openrewrite.java.tree.Expression;
import org.openrewrite.java.tree.Flag;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.JLeftPadded;
import org.openrewrite.java.tree.JavaSourceFile;
import org.openrewrite.java.tree.JavaType;
import org.openrewrite.java.tree.Space;
import org.openrewrite.java.tree.Statement;
import org.openrewrite.java.tree.TextComment;
import org.openrewrite.java.tree.TypeTree;
import org.openrewrite.java.tree.TypeUtils;
import org.openrewrite.marker.Markers;

import lombok.EqualsAndHashCode;
import lombok.Value;

/**
 * Quarkus 4 comes with Jackson 3, in which {@code ObjectMapper} is immutable: {@code io.quarkus.jackson.ObjectMapperCustomizer}
 * is gone and {@code io.quarkus.jackson.JsonMapperBuilderCustomizer} customizes the {@code JsonMapper.Builder} instead.
 * <p>
 * This recipe moves the customizers to the new interface and the configuration calls from the mapper to the builder.
 * What can't be moved gets a TODO comment.
 * <p>
 * Must run before the Jackson packages are renamed: it produces Jackson 2 code ({@code JsonMapper.Builder} exists there too),
 * so that the rest of the Jackson 3 migration applies to the builder calls.
 */
@Value
@EqualsAndHashCode(callSuper = false)
public class MigrateObjectMapperCustomizer extends Recipe {

    private static final String OBJECT_MAPPER_CUSTOMIZER = "io.quarkus.jackson.ObjectMapperCustomizer";
    private static final String JSON_MAPPER_BUILDER_CUSTOMIZER = "io.quarkus.jackson.JsonMapperBuilderCustomizer";
    private static final String OBJECT_MAPPER = "com.fasterxml.jackson.databind.ObjectMapper";
    private static final String JSON_MAPPER = "com.fasterxml.jackson.databind.json.JsonMapper";
    private static final String MAPPER_BUILDER = "com.fasterxml.jackson.databind.cfg.MapperBuilder";

    private static final String CUSTOMIZER_CONTEXT = "QUARKUS_OBJECT_MAPPER_CUSTOMIZER_CONTEXT";
    private static final String BUILDER_NAME = "builder";

    /**
     * {@code ObjectMapper} configuration methods and their {@code MapperBuilder} equivalent.
     * <p>
     * Follows {@code SetterToBuilderMapping} of the upstream {@code MigrateMapperSettersToBuilder} recipe, minus the
     * deprecated {@code enableDefaultTyping()} family that needs more than a rename. The names are the Jackson 2
     * ones: the rest of the Jackson 3 migration takes it from there.
     */
    private static final Map<String, String> MAPPER_TO_BUILDER = new HashMap<>();

    static {
        MAPPER_TO_BUILDER.put("configure", "configure");
        MAPPER_TO_BUILDER.put("enable", "enable");
        MAPPER_TO_BUILDER.put("disable", "disable");
        MAPPER_TO_BUILDER.put("registerModule", "addModule");
        MAPPER_TO_BUILDER.put("registerModules", "addModules");
        MAPPER_TO_BUILDER.put("findAndRegisterModules", "findAndAddModules");
        MAPPER_TO_BUILDER.put("addMixIn", "addMixIn");
        MAPPER_TO_BUILDER.put("registerSubtypes", "registerSubtypes");
        MAPPER_TO_BUILDER.put("addHandler", "addHandler");
        MAPPER_TO_BUILDER.put("clearProblemHandlers", "clearProblemHandlers");
        MAPPER_TO_BUILDER.put("activateDefaultTyping", "activateDefaultTyping");
        MAPPER_TO_BUILDER.put("activateDefaultTypingAsProperty", "activateDefaultTypingAsProperty");
        MAPPER_TO_BUILDER.put("deactivateDefaultTyping", "deactivateDefaultTyping");
        MAPPER_TO_BUILDER.put("setDefaultTyping", "setDefaultTyping");
        MAPPER_TO_BUILDER.put("setFilterProvider", "filterProvider");
        MAPPER_TO_BUILDER.put("setSerializerFactory", "serializerFactory");
        MAPPER_TO_BUILDER.put("setDefaultPrettyPrinter", "defaultPrettyPrinter");
        MAPPER_TO_BUILDER.put("setInjectableValues", "injectableValues");
        MAPPER_TO_BUILDER.put("setNodeFactory", "nodeFactory");
        MAPPER_TO_BUILDER.put("setConstructorDetector", "constructorDetector");
        MAPPER_TO_BUILDER.put("setCacheProvider", "cacheProvider");
        MAPPER_TO_BUILDER.put("setAnnotationIntrospector", "annotationIntrospector");
        MAPPER_TO_BUILDER.put("setTypeFactory", "typeFactory");
        MAPPER_TO_BUILDER.put("setSubtypeResolver", "subtypeResolver");
        MAPPER_TO_BUILDER.put("setVisibility", "visibility");
        MAPPER_TO_BUILDER.put("setHandlerInstantiator", "handlerInstantiator");
        MAPPER_TO_BUILDER.put("setPropertyNamingStrategy", "propertyNamingStrategy");
        MAPPER_TO_BUILDER.put("setEnumNamingStrategy", "enumNamingStrategy");
        MAPPER_TO_BUILDER.put("setAccessorNaming", "accessorNaming");
        MAPPER_TO_BUILDER.put("setPolymorphicTypeValidator", "polymorphicTypeValidator");
        MAPPER_TO_BUILDER.put("setDateFormat", "defaultDateFormat");
        MAPPER_TO_BUILDER.put("setTimeZone", "defaultTimeZone");
        MAPPER_TO_BUILDER.put("setLocale", "defaultLocale");
        MAPPER_TO_BUILDER.put("setBase64Variant", "defaultBase64Variant");
        MAPPER_TO_BUILDER.put("setDefaultAttributes", "defaultAttributes");
        MAPPER_TO_BUILDER.put("setDefaultPropertyInclusion", "defaultPropertyInclusion");
        MAPPER_TO_BUILDER.put("setDefaultSetterInfo", "defaultSetterInfo");
        MAPPER_TO_BUILDER.put("setDefaultMergeable", "defaultMergeable");
        MAPPER_TO_BUILDER.put("setDefaultLeniency", "defaultLeniency");
        // the upstream UpdateSerializationInclusionConfiguration recipe takes this one further
        MAPPER_TO_BUILDER.put("setSerializationInclusion", "serializationInclusion");
    }

    @Override
    public String getDisplayName() {
        return "Migrate `ObjectMapperCustomizer` to `JsonMapperBuilderCustomizer`";
    }

    @Override
    public String getDescription() {
        return "With Jackson 3, `ObjectMapper` is immutable and Quarkus replaced `ObjectMapperCustomizer` with "
                + "`JsonMapperBuilderCustomizer`, which customizes the `JsonMapper.Builder`. "
                + "Configuration calls are moved from the mapper to the builder when they have an equivalent there, "
                + "the others are flagged with a TODO comment.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return Preconditions.check(new UsesType<>(OBJECT_MAPPER_CUSTOMIZER, false), new CustomizerVisitor());
    }

    /**
     * The {@code ObjectMapper} parameter of the customizer being visited.
     */
    private static final class CustomizerContext {
        final String mapperName;
        final String builderName;

        CustomizerContext(String mapperName, String builderName) {
            this.mapperName = mapperName;
            this.builderName = builderName;
        }
    }

    private static final class CustomizerVisitor extends JavaVisitor<ExecutionContext> {

        private final Map<UUID, String> todos = new HashMap<>();
        private JavaType.FullyQualified builderType;

        @Override
        public J visit(Tree tree, ExecutionContext ctx) {
            if (tree instanceof JavaSourceFile) {
                todos.clear();
                // the interface itself, wherever it is referenced: implementations, injection points, constants...
                doAfterVisit(new ChangeType(OBJECT_MAPPER_CUSTOMIZER, JSON_MAPPER_BUILDER_CUSTOMIZER, true).getVisitor());
            }
            return super.visit(tree, ctx);
        }

        @Override
        public J visitMethodDeclaration(J.MethodDeclaration method, ExecutionContext ctx) {
            if (!isCustomizeMethod(method) || builderType(ctx) == null) {
                return super.visitMethodDeclaration(method, ctx);
            }
            J.VariableDeclarations parameter = (J.VariableDeclarations) method.getParameters().get(0);
            String mapperName = parameter.getVariables().get(0).getSimpleName();
            getCursor().putMessage(CUSTOMIZER_CONTEXT, new CustomizerContext(mapperName, builderName(mapperName, method)));

            J.MethodDeclaration m = (J.MethodDeclaration) super.visitMethodDeclaration(method, ctx);

            m = m.withParameters(ListUtils.mapFirst(m.getParameters(), p -> useBuilderType((J.VariableDeclarations) p)));
            if (m.getMethodType() != null) {
                List<JavaType> parameterTypes = new ArrayList<>();
                parameterTypes.add(builderType);
                m = m.withMethodType(m.getMethodType().withParameterTypes(parameterTypes));
            }
            maybeAddImport(JSON_MAPPER);
            maybeRemoveImport(OBJECT_MAPPER);
            return m;
        }

        @Override
        public J visitLambda(J.Lambda lambda, ExecutionContext ctx) {
            if (!isCustomizerLambda(lambda) || builderType(ctx) == null) {
                return super.visitLambda(lambda, ctx);
            }
            J.VariableDeclarations parameter = (J.VariableDeclarations) lambda.getParameters().getParameters().get(0);
            String mapperName = parameter.getVariables().get(0).getSimpleName();
            getCursor().putMessage(CUSTOMIZER_CONTEXT, new CustomizerContext(mapperName, builderName(mapperName, lambda)));

            J.Lambda l = (J.Lambda) super.visitLambda(lambda, ctx);

            if (parameter.getTypeExpression() != null) {
                l = l.withParameters(l.getParameters().withParameters(ListUtils.mapFirst(l.getParameters().getParameters(),
                        p -> useBuilderType((J.VariableDeclarations) p))));
                maybeAddImport(JSON_MAPPER);
                maybeRemoveImport(OBJECT_MAPPER);
            }
            return l;
        }

        @Override
        public J visitVariable(J.VariableDeclarations.NamedVariable variable, ExecutionContext ctx) {
            J.VariableDeclarations.NamedVariable v = (J.VariableDeclarations.NamedVariable) super.visitVariable(variable, ctx);
            CustomizerContext context = getCursor().getNearestMessage(CUSTOMIZER_CONTEXT);
            if (context != null && v.getVariableType() != null && isMapper(variable.getName(), context)) {
                v = v.withVariableType(v.getVariableType().withName(context.builderName).withType(builderType));
            }
            return v;
        }

        @Override
        public J visitIdentifier(J.Identifier identifier, ExecutionContext ctx) {
            CustomizerContext context = getCursor().getNearestMessage(CUSTOMIZER_CONTEXT);
            if (context == null || !isMapper(identifier, context)) {
                return super.visitIdentifier(identifier, ctx);
            }

            Object parent = getCursor().getParentTreeCursor().getValue();
            boolean declaration = parent instanceof J.VariableDeclarations.NamedVariable;
            boolean movedToBuilder = parent instanceof J.MethodInvocation
                    && ((J.MethodInvocation) parent).getSelect() == identifier
                    && builderMethodName((J.MethodInvocation) parent) != null;
            if (!declaration && !movedToBuilder) {
                if (parent instanceof J.MethodInvocation && ((J.MethodInvocation) parent).getSelect() == identifier) {
                    todo(noBuilderEquivalent((J.MethodInvocation) parent));
                } else {
                    todo(" TODO a JsonMapperBuilderCustomizer customizes the JsonMapper.Builder, the mapper is not available:"
                            + " migrate this usage manually.");
                }
            }

            return identifier.withSimpleName(context.builderName)
                    .withType(builderType)
                    .withFieldType(identifier.getFieldType().withName(context.builderName).withType(builderType));
        }

        @Override
        public J visitMethodInvocation(J.MethodInvocation method, ExecutionContext ctx) {
            CustomizerContext context = getCursor().getNearestMessage(CUSTOMIZER_CONTEXT);
            if (context == null || !isCalledOnMapper(method.getSelect(), context)) {
                return super.visitMethodInvocation(method, ctx);
            }

            String builderMethodName = builderMethodName(method);
            if (builderMethodName == null) {
                // on the mapper itself, the identifier is flagged when visited
                if (method.getSelect() instanceof J.MethodInvocation) {
                    todo(noBuilderEquivalent(method));
                }
                return super.visitMethodInvocation(method, ctx);
            }

            // the configuration methods return the mapper, the builder ones return the builder
            if (isResultUsed(method, getCursor().getParentTreeCursor().getValue())) {
                todo(" TODO " + builderMethodName + "() returns the JsonMapper.Builder, where " + method.getSimpleName()
                        + "() returned the ObjectMapper: migrate this usage manually.");
            }

            J.MethodInvocation m = (J.MethodInvocation) super.visitMethodInvocation(method, ctx);
            JavaType.Method builderMethod = builderMethod(builderMethodName, m);
            return m.withName(m.getName().withSimpleName(builderMethodName).withType(builderMethod))
                    .withMethodType(builderMethod);
        }

        @Override
        public J visitBlock(J.Block block, ExecutionContext ctx) {
            J.Block b = (J.Block) super.visitBlock(block, ctx);
            if (todos.isEmpty()) {
                return b;
            }
            return b.withStatements(ListUtils.map(b.getStatements(), statement -> {
                String todo = todos.remove(statement.getId());
                return todo == null ? statement : comment(statement, todo);
            }));
        }

        private static boolean isResultUsed(J.MethodInvocation method, Object parent) {
            if (parent instanceof J.MethodInvocation) {
                // chaining the next configuration call is fine, passing the result as an argument is not
                return ((J.MethodInvocation) parent).getSelect() != method;
            }
            return parent instanceof J.VariableDeclarations.NamedVariable || parent instanceof J.Assignment
                    || parent instanceof J.Return || parent instanceof J.NewClass || parent instanceof J.Parentheses
                    || parent instanceof J.TypeCast || parent instanceof J.Ternary;
        }

        private static boolean isCustomizeMethod(J.MethodDeclaration method) {
            JavaType.Method methodType = method.getMethodType();
            if (methodType == null || !"customize".equals(method.getSimpleName()) || method.getParameters().size() != 1
                    || !(method.getParameters().get(0) instanceof J.VariableDeclarations)) {
                return false;
            }
            return TypeUtils.isAssignableTo(OBJECT_MAPPER_CUSTOMIZER, methodType.getDeclaringType())
                    && TypeUtils.isOfClassType(((J.VariableDeclarations) method.getParameters().get(0)).getType(), OBJECT_MAPPER);
        }

        private static boolean isCustomizerLambda(J.Lambda lambda) {
            return TypeUtils.isOfClassType(lambda.getType(), OBJECT_MAPPER_CUSTOMIZER)
                    && lambda.getParameters().getParameters().size() == 1
                    && lambda.getParameters().getParameters().get(0) instanceof J.VariableDeclarations;
        }

        private static boolean isMapper(J.Identifier identifier, CustomizerContext context) {
            return identifier.getFieldType() != null
                    && identifier.getSimpleName().equals(context.mapperName)
                    && TypeUtils.isOfClassType(identifier.getFieldType().getType(), OBJECT_MAPPER);
        }

        /**
         * Whether the expression is the mapper, or a chain of configuration calls starting from it.
         */
        private static boolean isCalledOnMapper(Expression select, CustomizerContext context) {
            if (select instanceof J.Identifier) {
                return isMapper((J.Identifier) select, context);
            }
            return select instanceof J.MethodInvocation
                    && MAPPER_TO_BUILDER.containsKey(((J.MethodInvocation) select).getSimpleName())
                    && isCalledOnMapper(((J.MethodInvocation) select).getSelect(), context);
        }

        /**
         * The name of the builder method the mapper method moves to, {@code null} if there is none.
         */
        private String builderMethodName(J.MethodInvocation mapperMethod) {
            String builderMethodName = MAPPER_TO_BUILDER.get(mapperMethod.getSimpleName());
            if (builderMethodName == null) {
                return null;
            }
            for (JavaType.FullyQualified type = builderType; type != null; type = type.getSupertype()) {
                for (JavaType.Method candidate : type.getMethods()) {
                    if (candidate.getName().equals(builderMethodName)) {
                        return builderMethodName;
                    }
                }
            }
            return null;
        }

        /**
         * The builder method the arguments of the call resolve to, so that the recipes running next see the same
         * types as if the code had been written this way.
         */
        private JavaType.Method builderMethod(String name, J.MethodInvocation invocation) {
            List<Expression> arguments = new ArrayList<>(invocation.getArguments());
            arguments.removeIf(J.Empty.class::isInstance);
            for (JavaType.FullyQualified type = builderType; type != null; type = type.getSupertype()) {
                for (JavaType.Method candidate : type.getMethods()) {
                    if (candidate.getName().equals(name) && accepts(candidate, arguments)) {
                        return candidate.withReturnType(builderType);
                    }
                }
            }
            JavaType.Method mapperMethod = invocation.getMethodType();
            return mapperMethod == null ? null
                    : mapperMethod.withDeclaringType(JavaType.ShallowClass.build(MAPPER_BUILDER)).withName(name)
                            .withReturnType(builderType);
        }

        private static boolean accepts(JavaType.Method method, List<Expression> arguments) {
            List<JavaType> parameterTypes = method.getParameterTypes();
            boolean varargs = method.hasFlags(Flag.Varargs);
            if (varargs ? arguments.size() < parameterTypes.size() - 1 : arguments.size() != parameterTypes.size()) {
                return false;
            }
            for (int i = 0; i < arguments.size(); i++) {
                JavaType parameterType = parameterTypes.get(Math.min(i, parameterTypes.size() - 1));
                JavaType argumentType = arguments.get(i).getType();
                if (argumentType == null) {
                    continue;
                }
                if (varargs && i >= parameterTypes.size() - 1 && parameterType instanceof JavaType.Array
                        && !(argumentType instanceof JavaType.Array)) {
                    parameterType = ((JavaType.Array) parameterType).getElemType();
                }
                if (!TypeUtils.isAssignableTo(parameterType, argumentType)) {
                    return false;
                }
            }
            return true;
        }

        private J.VariableDeclarations useBuilderType(J.VariableDeclarations parameter) {
            TypeTree mapperTypeTree = parameter.getTypeExpression();
            if (mapperTypeTree == null) {
                return parameter;
            }
            J.Identifier jsonMapper = new J.Identifier(randomId(), Space.EMPTY, Markers.EMPTY, emptyList(), "JsonMapper",
                    builderType.getOwningClass(), null);
            J.Identifier builder = new J.Identifier(randomId(), Space.EMPTY, Markers.EMPTY, emptyList(), "Builder",
                    builderType, null);
            return parameter.withTypeExpression(new J.FieldAccess(randomId(), mapperTypeTree.getPrefix(), Markers.EMPTY,
                    jsonMapper, JLeftPadded.build(builder), builderType));
        }

        /**
         * The parameter is renamed to {@code builder}, unless the name is already used around.
         */
        private String builderName(String mapperName, J customizer) {
            J scope = getCursor().firstEnclosing(J.ClassDeclaration.class);
            AtomicBoolean used = new AtomicBoolean();
            new JavaIsoVisitor<AtomicBoolean>() {
                @Override
                public J.Identifier visitIdentifier(J.Identifier identifier, AtomicBoolean found) {
                    if (BUILDER_NAME.equals(identifier.getSimpleName())) {
                        found.set(true);
                    }
                    return identifier;
                }
            }.visit(scope == null ? customizer : scope, used);
            return used.get() ? mapperName : BUILDER_NAME;
        }

        private static String noBuilderEquivalent(J.MethodInvocation mapperMethod) {
            return " TODO ObjectMapper." + mapperMethod.getSimpleName() + "() has no equivalent on the JsonMapper.Builder"
                    + " that a JsonMapperBuilderCustomizer customizes: migrate this call manually.";
        }

        /**
         * Flags the statement being visited, the comment is added once the statement has been visited.
         */
        private void todo(String comment) {
            for (Cursor cursor = getCursor(); cursor != null; cursor = cursor.getParent()) {
                Cursor parent = cursor.getParentTreeCursor();
                if (cursor.getValue() instanceof Statement && parent.getValue() instanceof J.Block) {
                    todos.putIfAbsent(((Statement) cursor.getValue()).getId(), comment);
                    return;
                }
                if (parent.getValue() instanceof SourceFile) {
                    return;
                }
            }
        }

        private static Statement comment(Statement statement, String text) {
            Space prefix = statement.getPrefix();
            for (Comment existing : prefix.getComments()) {
                if (existing instanceof TextComment && ((TextComment) existing).getText().equals(text)) {
                    return statement;
                }
            }
            List<Comment> comments = new ArrayList<>(prefix.getComments());
            comments.add(new TextComment(false, text, "\n" + prefix.getIndent(), Markers.EMPTY));
            return statement.withPrefix(prefix.withComments(comments));
        }

        /**
         * {@code JsonMapper.Builder} with all its methods, the way the Java parser would attribute it.
         */
        private JavaType.FullyQualified builderType(ExecutionContext ctx) {
            if (builderType == null) {
                builderType = JavaParser.fromJavaVersion()
                        .classpathFromResources(ctx, "jackson-annotations-2", "jackson-core-2", "jackson-databind-2")
                        .build()
                        .parse("class QuarkusJsonMapperBuilderHolder { " + JSON_MAPPER + ".Builder builder; }")
                        .findFirst()
                        .map(J.CompilationUnit.class::cast)
                        .map(cu -> (J.VariableDeclarations) cu.getClasses().get(0).getBody().getStatements().get(0))
                        .map(field -> TypeUtils.asFullyQualified(field.getType()))
                        .orElse(null);
            }
            return builderType;
        }
    }
}
