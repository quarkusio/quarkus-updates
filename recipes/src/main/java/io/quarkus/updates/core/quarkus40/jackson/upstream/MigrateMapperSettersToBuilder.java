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

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.openrewrite.*;
import org.openrewrite.internal.ListUtils;
import org.openrewrite.java.*;
import org.openrewrite.java.search.SemanticallyEqual;
import org.openrewrite.java.search.UsesMethod;
import org.openrewrite.java.search.UsesType;
import org.openrewrite.java.tree.*;
import org.openrewrite.marker.Markers;
import org.openrewrite.trait.Comments;

import java.util.*;

import static java.util.Collections.emptyList;
import static java.util.Collections.reverse;
import static java.util.Collections.singleton;
import static java.util.Collections.singletonList;

@Getter
public class MigrateMapperSettersToBuilder extends Recipe {

    private static final String OBJECT_MAPPER = "com.fasterxml.jackson.databind.ObjectMapper";
    private static final String JSON_MAPPER = "com.fasterxml.jackson.databind.json.JsonMapper";
    private static final String JSON_FACTORY = "com.fasterxml.jackson.core.JsonFactory";
    private static final String DATAFORMAT_PACKAGE = "com.fasterxml.jackson.dataformat.";

    /**
     * All format-aligned mapper types that support the builder pattern.
     * Includes JsonMapper and all format-specific mappers from UseFormatAlignedObjectMappers.
     */
    private static final List<String> ALL_MAPPERS = Arrays.asList(
            JSON_MAPPER,
            "com.fasterxml.jackson.dataformat.avro.AvroMapper",
            "com.fasterxml.jackson.dataformat.cbor.databind.CBORMapper",
            "com.fasterxml.jackson.dataformat.csv.CsvMapper",
            "com.fasterxml.jackson.dataformat.ion.IonObjectMapper",
            "com.fasterxml.jackson.dataformat.smile.databind.SmileMapper",
            "com.fasterxml.jackson.dataformat.xml.XmlMapper",
            "com.fasterxml.jackson.dataformat.yaml.YAMLMapper"
    );

    private static final Map<MethodMatcher, String> MAPPER_CTORS;

    static {
        MAPPER_CTORS = new LinkedHashMap<>();
        for (String mapper : ALL_MAPPERS) {
            MAPPER_CTORS.put(new MethodMatcher(mapper + " <constructor>()"), mapper);
        }
    }

    private static final String INVOCATIONS_TO_REMOVE = "INVOCATIONS_TO_REMOVE";
    private static final String JSON_INCLUDE = "com.fasterxml.jackson.annotation.JsonInclude";
    private static final String BASIC_POLYMORPHIC_TYPE_VALIDATOR = "com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator";
    private static final String JACKSON_3_MIGRATION_GUIDE =
            "https://github.com/FasterXML/jackson/blob/main/jackson3/MIGRATING_TO_JACKSON_3.md" +
                    "#6-immutability-of-objectmapper-jsonfactory";

    private static final String KOTLIN_EXTENSIONS_PACKAGE = "com.fasterxml.jackson.module.kotlin";
    private static final String KOTLIN_EXTENSIONS_FQN = KOTLIN_EXTENSIONS_PACKAGE + ".ExtensionsKt";
    private static final String JACKSON_MAPPER_BUILDER_FQN = KOTLIN_EXTENSIONS_FQN + ".jacksonMapperBuilder";
    private static final String JACKSON_OBJECT_MAPPER_NAME = "jacksonObjectMapper";
    private static final String JACKSON_MAPPER_BUILDER_NAME = "jacksonMapperBuilder";
    private static final MethodMatcher JACKSON_OBJECT_MAPPER_MATCHER =
            new MethodMatcher(KOTLIN_EXTENSIONS_FQN + " " + JACKSON_OBJECT_MAPPER_NAME + "()");

    @RequiredArgsConstructor
    enum SetterToBuilderMapping {
        // Feature enable/disable/configure (covers all feature types via overloading)
        CONFIGURE("configure", "configure"),
        DISABLE("disable", "disable"),
        ENABLE("enable", "enable"),

        // Module registration
        REGISTER_MODULE("registerModule", "addModule"),
        REGISTER_MODULES("registerModules", "addModules"),
        FIND_AND_REGISTER_MODULES("findAndRegisterModules", "findAndAddModules"),

        // Mix-in & subtype registration
        ADD_MIX_IN("addMixIn", "addMixIn"),
        REGISTER_SUBTYPES("registerSubtypes", "registerSubtypes"),

        // Deserialization problem handlers
        ADD_HANDLER("addHandler", "addHandler"),
        CLEAR_PROBLEM_HANDLERS("clearProblemHandlers", "clearProblemHandlers"),

        // Default typing
        ACTIVATE_DEFAULT_TYPING("activateDefaultTyping", "activateDefaultTyping"),
        ACTIVATE_DEFAULT_TYPING_AS_PROPERTY("activateDefaultTypingAsProperty", "activateDefaultTypingAsProperty"),
        DEACTIVATE_DEFAULT_TYPING("deactivateDefaultTyping", "deactivateDefaultTyping"),
        SET_DEFAULT_TYPING("setDefaultTyping", "setDefaultTyping"),
        // Deprecated since 2.10 and removed in 3; Jackson 2 implements them by delegating to
        // activateDefaultTyping*/deactivateDefaultTyping with a validator that allows every subtype.
        // LaissezFaireSubTypeValidator is not public in Jackson 3, so an equivalent validator is built instead.
        ENABLE_DEFAULT_TYPING("enableDefaultTyping", "activateDefaultTyping"),
        ENABLE_DEFAULT_TYPING_AS_PROPERTY("enableDefaultTypingAsProperty", "activateDefaultTypingAsProperty"),
        DISABLE_DEFAULT_TYPING("disableDefaultTyping", "deactivateDefaultTyping"),

        // Serialization settings
        SET_FILTER_PROVIDER("setFilterProvider", "filterProvider"),
        SET_SERIALIZER_FACTORY("setSerializerFactory", "serializerFactory"),
        SET_DEFAULT_PRETTY_PRINTER("setDefaultPrettyPrinter", "defaultPrettyPrinter"),

        // Deserialization settings
        SET_INJECTABLE_VALUES("setInjectableValues", "injectableValues"),
        SET_NODE_FACTORY("setNodeFactory", "nodeFactory"),
        SET_CONSTRUCTOR_DETECTOR("setConstructorDetector", "constructorDetector"),
        SET_CACHE_PROVIDER("setCacheProvider", "cacheProvider"),

        // Introspection & naming
        SET_ANNOTATION_INTROSPECTOR("setAnnotationIntrospector", "annotationIntrospector"),
        SET_TYPE_FACTORY("setTypeFactory", "typeFactory"),
        SET_SUBTYPES_RESOLVER("setSubtypeResolver", "subtypeResolver"),
        SET_VISIBILITY("setVisibility", "visibility"),
        SET_HANDLER_INSTANTIATOR("setHandlerInstantiator", "handlerInstantiator"),
        SET_PROPERTY_NAMING_STRATEGY("setPropertyNamingStrategy", "propertyNamingStrategy"),
        SET_ENUM_NAMING_STRATEGY("setEnumNamingStrategy", "enumNamingStrategy"),
        SET_ACCESSOR_NAMING("setAccessorNaming", "accessorNaming"),
        SET_POLYMORPHIC_TYPE_VALIDATOR("setPolymorphicTypeValidator", "polymorphicTypeValidator"),

        // Global defaults
        SET_DATE_FORMAT("setDateFormat", "defaultDateFormat"),
        SET_TIME_ZONE("setTimeZone", "defaultTimeZone"),
        SET_LOCALE("setLocale", "defaultLocale"),
        SET_BASE64_VARIANT("setBase64Variant", "defaultBase64Variant"),
        SET_DEFAULT_ATTRIBUTES("setDefaultAttributes", "defaultAttributes"),
        SET_DEFAULT_PROPERTY_INCLUSION("setDefaultPropertyInclusion", "defaultPropertyInclusion"),
        SET_DEFAULT_SETTER_INFO("setDefaultSetterInfo", "defaultSetterInfo"),
        SET_DEFAULT_MERGEABLE("setDefaultMergeable", "defaultMergeable"),
        SET_DEFAULT_LENIENCY("setDefaultLeniency", "defaultLeniency"),

        // SPECIAL CASES
        // UpdateSerializationInclusionConfiguration will take this one further
        SET_SERIALIZATION_INCLUSION("setSerializationInclusion", "serializationInclusion");

        final String setterName;
        final String builderName;

        private static final Map<String, SetterToBuilderMapping> BY_SETTER_NAME;

        static {
            Map<String, SetterToBuilderMapping> map = new HashMap<>();
            for (SetterToBuilderMapping m : values()) {
                map.put(m.setterName, m);
            }
            BY_SETTER_NAME = map;
        }

        static @Nullable SetterToBuilderMapping fromSetter(String name) {
            return BY_SETTER_NAME.get(name);
        }
    }

    final String displayName = "Migrate mapper setter calls to builder pattern";
    final String description = "In Jackson 3, `JsonMapper` and other format-aligned mappers are immutable. " +
            "Configuration methods like `setFilterProvider`, `addMixIn`, `disable`, `enable`, etc. " +
            "must be called on the builder instead. This recipe migrates setter calls to the builder " +
            "pattern when safe, or adds TODO comments when automatic migration is not possible.";
    final Set<String> tags = singleton("jackson-3");

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        List<TreeVisitor<?, ExecutionContext>> preconditions = new ArrayList<>();
        for (String mapper : ALL_MAPPERS) {
            preconditions.add(new UsesType<>(mapper, false));
        }
        // https://github.com/openrewrite/rewrite/issues/7434
        preconditions.add(new UsesType<>(OBJECT_MAPPER, false));
        preconditions.add(new UsesMethod<>(KOTLIN_EXTENSIONS_FQN + " " + JACKSON_OBJECT_MAPPER_NAME + "()", false));
        Set<UUID> reclaimableFinalDecls = new HashSet<>();
        return Preconditions.check(
                Preconditions.or(preconditions.toArray(new TreeVisitor[0])),
                new JavaVisitor<ExecutionContext>() {

                    @Override
                    public J visitBlock(J.Block block, ExecutionContext ctx) {
                        J visited = super.visitBlock(block, ctx);
                        if (visited != block) {
                            doAfterVisit(new UpdateSerializationInclusionConfiguration().getVisitor());
                            doAfterVisit(new UpdateAutoDetectVisibilityConfiguration().getVisitor());
                            doAfterVisit(coalesceRebuildAssignments());
                            doAfterVisit(foldRebuildIntoInitializer());
                            if (!reclaimableFinalDecls.isEmpty()) {
                                doAfterVisit(unfinalizeDeclarations(reclaimableFinalDecls));
                            }
                        }
                        return visited;
                    }

                    @Override
                    public J visitNewClass(J.NewClass newClass, ExecutionContext ctx) {
                        J.NewClass nc = (J.NewClass) super.visitNewClass(newClass, ctx);

                        String mapperFqn = matchingMapperFqn(nc);
                        if (mapperFqn == null) {
                            return nc;
                        }

                        // Skip if constructor is part of a fluent chain - handled by visitMethodInvocation
                        if (getCursor().getParentTreeCursor().getValue() instanceof J.MethodInvocation) {
                            return nc;
                        }

                        List<J.Identifier> aliases = new ArrayList<>();
                        Cursor owner = enclosingOwnerCursor(getCursor(), aliases);
                        if (owner == null) {
                            return nc;
                        }
                        J.Identifier varIdent = ownerVariable(owner);

                        J.Block block = getCursor().firstEnclosing(J.Block.class);
                        if (block == null) {
                            return nc;
                        }

                        // Collect setter calls that appear after the constructor
                        List<Statement> movableStmts = new ArrayList<>();
                        boolean[] setterUsesIntermediate = {false};
                        List<J.MethodInvocation> builderSetters = collectStandaloneSetters(
                                block, varIdent, aliases, new HashSet<>(), movableStmts, setterUsesIntermediate);

                        if (builderSetters.isEmpty()) {
                            return nc;
                        }

                        // Mark setter invocations for removal
                        Cursor blockCursor = getCursor().dropParentUntil(J.Block.class::isInstance);
                        Set<UUID> toRemove = blockCursor.getMessage(INVOCATIONS_TO_REMOVE);
                        if (toRemove == null) {
                            toRemove = new HashSet<>();
                            blockCursor.putMessage(INVOCATIONS_TO_REMOVE, toRemove);
                        }
                        for (J.MethodInvocation setter : builderSetters) {
                            toRemove.add(setter.getId());
                        }

                        // J.NewClass implements Statement, so walk up past it to the block-level stmt.
                        if (setterUsesIntermediate[0] && !movableStmts.isEmpty()) {
                            Statement mapperStmt = owner.getValue() instanceof J.VariableDeclarations.NamedVariable ?
                                    owner.firstEnclosing(J.VariableDeclarations.class) : owner.getValue();
                            if (mapperStmt != null) {
                                doAfterVisit(relocateBeforeMapper(mapperStmt, movableStmts));
                            }
                        }

                        doAfterVisit(inlineWrappedVariable());
                        // Clean up empty init blocks after setter removal
                        doAfterVisit(removeEmptyInitBlocks());

                        return applyBuilderTemplate(mapperFqn, builderSetters, null, factoryArgument(nc), emptyList(),
                                nc.getCoordinates().replace(), ctx);
                    }

                    @Override
                    public @Nullable J visitMethodInvocation(J.MethodInvocation method, ExecutionContext ctx) {
                        J.MethodInvocation mi = (J.MethodInvocation) super.visitMethodInvocation(method, ctx);

                        // Check if this invocation should be removed (builder migration case)
                        Set<UUID> toRemove = getCursor().getNearestMessage(INVOCATIONS_TO_REMOVE);
                        if (toRemove != null && toRemove.contains(mi.getId())) {
                            return null;
                        }

                        // Check for fluent chain on new Mapper()
                        if (isFluentChainHead(method)) {
                            J result = tryMigrateFluentChain(mi, ctx);
                            if (result != null) {
                                return result;
                            }
                        }

                        Expression select = mi.getSelect();
                        if (!(select instanceof J.Identifier) &&
                                !(select instanceof J.FieldAccess &&
                                        ((J.FieldAccess) select).getTarget() instanceof J.Identifier)) {
                            return mi;
                        }

                        String matchedMapper = matchingMapperType(select.getType());
                        if (matchedMapper == null && TypeUtils.isAssignableTo(OBJECT_MAPPER, select.getType())) {
                            matchedMapper = OBJECT_MAPPER;
                        }
                        if (matchedMapper == null) {
                            return mi;
                        }

                        SetterToBuilderMapping mapping = SetterToBuilderMapping.fromSetter(mi.getName().getSimpleName());
                        if (mapping == null) {
                            return mi;
                        }

                        boolean hasBuilder = !OBJECT_MAPPER.equals(matchedMapper);
                        if (hasBuilder && isTopLevelStatement(getCursor()) && isReassignableReceiver(select, getCursor())) {
                            J rebuilt = rewriteAsRebuildAssignment(mi, select, matchedMapper, mapping, ctx);
                            if (rebuilt != null) {
                                return rebuilt;
                            }
                        }

                        if (hasBuilder && isTopLevelStatement(getCursor())) {
                            UUID declToUnfinalize = reclaimableFinalLocalDeclarationId(select, getCursor());
                            if (declToUnfinalize != null) {
                                J rebuilt = rewriteAsRebuildAssignment(mi, select, matchedMapper, mapping, ctx);
                                if (rebuilt != null) {
                                    reclaimableFinalDecls.add(declToUnfinalize);
                                    return rebuilt;
                                }
                            }
                        }

                        // Not eligible for builder migration - add a TODO comment
                        String simpleMapperName = matchedMapper.substring(matchedMapper.lastIndexOf('.') + 1);
                        String commentText = String.format(
                                " TODO %s could not be folded to the builder of %s. " +
                                        "Use mapper.rebuild().%s(...).build() or move to the mapper's instantiation site.",
                                mapping.setterName, simpleMapperName, mapping.builderName);

                        // ####################################################################################################
                        // # QUARKUS CHANGE - START
                        // #
                        // # With the OpenRewrite version this project builds against, the line comment swallows the call when
                        // # the call does not start its line. Upstream line:
                        // #
                        // # return Comments.of(new Cursor(getCursor().getParentOrThrow(), mi)).comment(commentText);
                        // ####################################################################################################
                        return io.quarkus.updates.core.quarkus40.jackson.OldRewriteCompat.keepCodeOutOfLineComment(
                                Comments.of(new Cursor(getCursor().getParentOrThrow(), mi)).comment(commentText), getCursor());
                        // ####################################################################################################
                        // # QUARKUS CHANGE - END
                        // ####################################################################################################
                    }

                    private boolean argumentReferencesAny(J.MethodInvocation mi, Set<J.Identifier> intermediateVars) {
                        return !new JavaIsoVisitor<Set<Boolean>>() {
                            @Override
                            public J.Identifier visitIdentifier(J.Identifier ident, Set<Boolean> set) {
                                for (J.Identifier iv : intermediateVars) {
                                    if (SemanticallyEqual.areEqual(ident, iv)) {
                                        set.add(true);
                                    }
                                }
                                return ident;
                            }
                        }.reduce(mi.getArguments(), new HashSet<>()).isEmpty();
                    }

                    private boolean isCallOnVariable(J.MethodInvocation mi, J.Identifier varIdent) {
                        if (!(mi.getSelect() instanceof J.Identifier)) {
                            return false;
                        }
                        J.Identifier sel = (J.Identifier) mi.getSelect();
                        // Use name + type comparison instead of SemanticallyEqual, because Kotlin
                        // sets different fieldType owners for declarations vs usages of local variables
                        return sel.getSimpleName().equals(varIdent.getSimpleName()) &&
                                TypeUtils.isOfType(sel.getType(), varIdent.getType());
                    }

                    private boolean isSetterReturnType(J.MethodInvocation mi) {
                        JavaType.Method methodType = mi.getMethodType();
                        if (methodType == null) {
                            return false;
                        }
                        JavaType returnType = methodType.getReturnType();
                        if (returnType == JavaType.Primitive.Void) {
                            return mi.getName().getSimpleName().startsWith("set");
                        }
                        return TypeUtils.isAssignableTo(OBJECT_MAPPER, returnType);
                    }

                    private boolean referencesAnyVariable(Statement stmt, List<J.Identifier> varIdents) {
                        for (J.Identifier varIdent : varIdents) {
                            if (referencesVariable(stmt, varIdent)) {
                                return true;
                            }
                        }
                        return false;
                    }

                    private boolean referencesVariable(Statement stmt, J.Identifier varIdent) {
                        return !new JavaIsoVisitor<Set<Boolean>>() {
                            @Override
                            public J.Identifier visitIdentifier(J.Identifier ident, Set<Boolean> set) {
                                // Use name + type comparison instead of SemanticallyEqual for Kotlin compatibility
                                if (ident.getSimpleName().equals(varIdent.getSimpleName()) &&
                                        TypeUtils.isOfType(ident.getType(), varIdent.getType())) {
                                    set.add(true);
                                }
                                return ident;
                            }
                        }.reduce(stmt, new HashSet<>()).isEmpty();
                    }

                    /**
                     * Check if this method invocation is the outermost call in a fluent chain
                     * (i.e., it is not itself the select of another method invocation).
                     */
                    private boolean isFluentChainHead(J.MethodInvocation method) {
                        Object parent = getCursor().getParentTreeCursor().getValue();
                        if (parent instanceof J.MethodInvocation) {
                            return ((J.MethodInvocation) parent).getSelect() != method;
                        }
                        return true;
                    }

                    /**
                     * Used as a fallback signal for matching the Kotlin top-level extension function. (https://github.com/openrewrite/rewrite/issues/7434)
                     */
                    private boolean compilationUnitImportsJacksonObjectMapper() {
                        JavaSourceFile cu = getCursor().firstEnclosing(JavaSourceFile.class);
                        if (cu == null) {
                            return false;
                        }
                        String expected = KOTLIN_EXTENSIONS_PACKAGE + "." + JACKSON_OBJECT_MAPPER_NAME;
                        for (J.Import imp : cu.getImports()) {
                            if (expected.equals(imp.getTypeName()) ||
                                    imp.getQualid().isFullyQualifiedClassReference(expected)) {
                                return true;
                            }
                        }
                        return false;
                    }

                    /**
                     * If this method invocation is the outermost call of a fluent chain rooted
                     * at a format-aligned mapper constructor, migrate the chain to the builder pattern.
                     * When the chain is assigned to a variable, also collects standalone setter calls
                     * that follow the assignment and folds them into the builder.
                     */
                    private @Nullable J tryMigrateFluentChain(J.MethodInvocation mi, ExecutionContext ctx) {
                        String[] mapperHolder = new String[2];
                        List<J.MethodInvocation> chainCalls = collectFluentChain(mi, mapperHolder,
                                compilationUnitImportsJacksonObjectMapper());
                        if (chainCalls == null) {
                            return null;
                        }

                        String mapperFqn = mapperHolder[0];
                        String builderEntry = mapperHolder[1];

                        // Split chain into known setters (prefix) and remaining calls (suffix).
                        // A Kotlin `.apply { this.setX(...); setY(...) }` whose body is entirely known setters is collected also.
                        List<J.MethodInvocation> setterCalls = new ArrayList<>();
                        List<J.MethodInvocation> suffixCalls = new ArrayList<>();
                        boolean hitUnknown = false;
                        for (J.MethodInvocation call : chainCalls) {
                            if (!hitUnknown) {
                                if (SetterToBuilderMapping.fromSetter(call.getName().getSimpleName()) != null) {
                                    setterCalls.add(call);
                                    continue;
                                }
                                ApplyBlockResult applyResult = tryUnwrapApplyBlock(call);
                                if (applyResult != null) {
                                    setterCalls.addAll(applyResult.extractedSetters);
                                    if (applyResult.remainingApply != null) {
                                        suffixCalls.add(applyResult.remainingApply);
                                        hitUnknown = true;
                                    }
                                    continue;
                                }
                                hitUnknown = true;
                            }
                            suffixCalls.add(call);
                        }

                        // Need at least one known setter to migrate
                        if (setterCalls.isEmpty()) {
                            return null;
                        }

                        // When the fluent chain is directly assigned to a variable, also collect
                        // standalone setter calls that follow the assignment statement
                        List<J.Identifier> aliases = new ArrayList<>();
                        Cursor owner = enclosingOwnerCursor(getCursor(), aliases);
                        if (owner != null) {
                            J.Identifier varIdent = ownerVariable(owner);
                            J.Block block = getCursor().firstEnclosing(J.Block.class);
                            if (block != null) {
                                List<Statement> movableStmts = new ArrayList<>();
                                boolean[] setterUsesIntermediate = {false};
                                List<J.MethodInvocation> standaloneSetters = collectStandaloneSetters(
                                        block, varIdent, aliases, new HashSet<>(), movableStmts, setterUsesIntermediate);
                                if (!standaloneSetters.isEmpty()) {
                                    setterCalls.addAll(standaloneSetters);

                                    // Mark standalone setters for removal
                                    Cursor blockCursor = getCursor().dropParentUntil(J.Block.class::isInstance);
                                    Set<UUID> toRemove = blockCursor.getMessage(INVOCATIONS_TO_REMOVE);
                                    if (toRemove == null) {
                                        toRemove = new HashSet<>();
                                        blockCursor.putMessage(INVOCATIONS_TO_REMOVE, toRemove);
                                    }
                                    for (J.MethodInvocation setter : standaloneSetters) {
                                        toRemove.add(setter.getId());
                                    }

                                    if (setterUsesIntermediate[0] && !movableStmts.isEmpty()) {
                                        Statement mapperStmt = owner.getValue() instanceof J.VariableDeclarations.NamedVariable ?
                                                owner.firstEnclosing(J.VariableDeclarations.class) : owner.getValue();
                                        if (mapperStmt != null) {
                                            doAfterVisit(relocateBeforeMapper(mapperStmt, movableStmts));
                                        }
                                    }

                                    doAfterVisit(inlineWrappedVariable());
                                    doAfterVisit(removeEmptyInitBlocks());
                                }
                            }
                        }

                        Expression root = chainCalls.get(0).getSelect();
                        return applyBuilderTemplate(mapperFqn, setterCalls, builderEntry,
                                root instanceof J.NewClass ? factoryArgument((J.NewClass) root) : null, suffixCalls,
                                mi.getCoordinates().replace(), ctx);
                    }

                    /**
                     * Collect standalone setter calls on a variable that appear after the variable's
                     * declaration/assignment. Stops collecting when the variable is referenced in a
                     * non-setter context (e.g., passed to another method). Both known and unknown
                     * setters are collected; unknown setters will get TODO comments in the builder chain.
                     * <p>
                     * Safe statements between the mapper and the last setter are added to
                     * {@code movableStmtsOut}; {@code setterUsesIntermediateOut[0]} is set when a
                     * collected setter references a variable declared in one of them — the caller
                     * must relocate them before the mapper to keep the folded builder well-formed.
                     */
                    private List<J.MethodInvocation> collectStandaloneSetters(
                            J.Block block, J.Identifier varIdent, List<J.Identifier> aliases,
                            Set<J.Identifier> intermediateVars,
                            List<Statement> movableStmtsOut, boolean[] setterUsesIntermediateOut) {
                        List<J.MethodInvocation> setters = new ArrayList<>();
                        boolean pastDeclaration = false;
                        boolean collecting = true;

                        for (Statement stmt : block.getStatements()) {
                            if (!collecting) {
                                break;
                            }

                            // Skip until we're past the declaration/assignment
                            if (!pastDeclaration) {
                                J.VariableDeclarations vd = extractVariableDeclarations(stmt);
                                if (vd != null && vd.getVariables().stream()
                                        .anyMatch(v -> SemanticallyEqual.areEqual(v.getName(), varIdent))) {
                                    pastDeclaration = true;
                                    continue;
                                }
                                if (stmt instanceof J.Assignment) {
                                    J.Assignment a = (J.Assignment) stmt;
                                    if (a.getVariable() instanceof J.Identifier &&
                                            SemanticallyEqual.areEqual(a.getVariable(), varIdent)) {
                                        pastDeclaration = true;
                                        continue;
                                    }
                                }
                                continue;
                            }

                            if (referencesAnyVariable(stmt, aliases)) {
                                collecting = false;
                                continue;
                            }

                            // Look inside init blocks for setter calls (must be checked BEFORE
                            // extractMethodInvocation, which would visit into the block and find
                            // only the first MI)
                            if (stmt instanceof J.Block) {
                                J.VariableDeclarations outerVd = extractVariableDeclarations(stmt);
                                if (outerVd != null) {
                                    for (J.VariableDeclarations.NamedVariable v : outerVd.getVariables()) {
                                        intermediateVars.add(v.getName());
                                    }
                                }
                                for (Statement innerStmt : ((J.Block) stmt).getStatements()) {
                                    if (!collecting) {
                                        break;
                                    }
                                    J.MethodInvocation initMi = isSimpleExpressionStatement(innerStmt) ?
                                            extractMethodInvocation(innerStmt) : null;
                                    if (initMi != null && isCallOnVariable(initMi, varIdent)) {
                                        if (SetterToBuilderMapping.fromSetter(initMi.getName().getSimpleName()) == null &&
                                                !isSetterReturnType(initMi)) {
                                            collecting = false;
                                            continue;
                                        }
                                        if (argumentReferencesAny(initMi, intermediateVars)) {
                                            setterUsesIntermediateOut[0] = true;
                                        }
                                        setters.add(initMi);
                                        continue;
                                    }
                                    if (referencesVariable(innerStmt, varIdent)) {
                                        collecting = false;
                                    }
                                }
                                continue;
                            }

                            J.MethodInvocation mi = isSimpleExpressionStatement(stmt) ?
                                    extractMethodInvocation(stmt) : null;
                            if (mi != null && isCallOnVariable(mi, varIdent)) {
                                if (SetterToBuilderMapping.fromSetter(mi.getName().getSimpleName()) == null &&
                                        !isSetterReturnType(mi)) {
                                    collecting = false;
                                    continue;
                                }
                                if (argumentReferencesAny(mi, intermediateVars)) {
                                    setterUsesIntermediateOut[0] = true;
                                }
                                setters.add(mi);
                                continue;
                            }

                            if (referencesVariable(stmt, varIdent)) {
                                collecting = false;
                                continue;
                            }

                            movableStmtsOut.add(stmt);
                            J.VariableDeclarations vd = extractVariableDeclarations(stmt);
                            if (vd != null) {
                                for (J.VariableDeclarations.NamedVariable v : vd.getVariables()) {
                                    intermediateVars.add(v.getName());
                                }
                            }
                        }

                        return setters;
                    }

                    /**
                     * Builds and applies the {@code Mapper.builder()...build()} template for a list of setter calls.
                     */
                    private J applyBuilderTemplate(String mapperFqn, List<J.MethodInvocation> setters,
                                                   @Nullable String builderEntry, @Nullable Expression factory,
                                                   List<J.MethodInvocation> suffixCalls,
                                                   JavaCoordinates coordinates, ExecutionContext ctx) {
                        String simpleMapperName = mapperFqn.substring(mapperFqn.lastIndexOf('.') + 1);
                        String entryExpr = builderEntry != null ? builderEntry :
                                simpleMapperName + (factory == null ? ".builder()" : ".builder(#{any()})");
                        StringBuilder templateCode = new StringBuilder(entryExpr);
                        List<Expression> templateArgs = new ArrayList<>();
                        StringBuilder declaredCode = new StringBuilder(entryExpr);
                        List<Expression> declaredArgs = new ArrayList<>();
                        if (factory != null) {
                            templateArgs.add(factory);
                            declaredArgs.add(factory);
                        }
                        boolean undeclaredSetters = false;
                        for (J.MethodInvocation setter : setters) {
                            SetterToBuilderMapping mapping = SetterToBuilderMapping.fromSetter(setter.getName().getSimpleName());
                            if (mapping != null) {
                                appendBuilderCall(setter, mapping, templateCode, templateArgs);
                                appendBuilderCall(setter, mapping, declaredCode, declaredArgs);
                            } else {
                                undeclaredSetters = true;
                                String methodName = setter.getName().getSimpleName();
                                appendComments(setter.getPrefix().getComments(), templateCode);
                                templateCode.append(String.format("\n // TODO %s was removed from %s in Jackson 3.", methodName, simpleMapperName));
                                templateCode.append("\n.").append(methodName).append("(");
                                boolean first = true;
                                for (Expression arg : setter.getArguments()) {
                                    if (arg instanceof J.Empty) {
                                        continue;
                                    }
                                    if (!first) {
                                        templateCode.append(", ");
                                    }
                                    first = false;
                                    templateCode.append("#{any()}");
                                    templateArgs.add(arg);
                                }
                                templateCode.append(")");
                            }
                        }
                        templateCode.append("\n.build()");
                        declaredCode.append("\n.build()");

                        boolean useKotlinFactory = builderEntry != null &&
                                builderEntry.startsWith(JACKSON_MAPPER_BUILDER_NAME);
                        if (useKotlinFactory) {
                            // Kotlin top-level extension functions are imported by their bare name
                            // (e.g. `import com.fasterxml.jackson.module.kotlin.jacksonMapperBuilder`),
                            // not as a static member of the synthetic `ExtensionsKt` class.
                            maybeRemoveImport(KOTLIN_EXTENSIONS_PACKAGE + "." + JACKSON_OBJECT_MAPPER_NAME);
                            maybeAddImport(KOTLIN_EXTENSIONS_PACKAGE + "." + JACKSON_MAPPER_BUILDER_NAME, false);
                        } else {
                            maybeAddImport(mapperFqn);
                        }

                        JavaParser.Builder<?, ?> parser = templateParser(mapperFqn, useKotlinFactory, ctx);

                        for (J.MethodInvocation setter : setters) {
                            String setterName = setter.getName().getSimpleName();
                            if ("enableDefaultTyping".equals(setterName) || "enableDefaultTypingAsProperty".equals(setterName)) {
                                maybeAddImport(BASIC_POLYMORPHIC_TYPE_VALIDATOR);
                                break;
                            }
                        }

                        J built = builderTemplate(templateCode.toString(), mapperFqn, parser, useKotlinFactory)
                                .apply(getCursor(), coordinates, templateArgs.toArray());
                        if (undeclaredSetters && built instanceof Expression) {
                            built = withTypesOf((Expression) built,
                                    builderTemplate(declaredCode.toString(), mapperFqn, parser, useKotlinFactory)
                                            .apply(getCursor(), coordinates, declaredArgs.toArray()));
                        }

                        // Reattach non-setter calls that followed the known setters by swapping
                        // each suffix's select to the previous result. Keeping the original
                        // J.MethodInvocation nodes preserves formatting details the JavaTemplate
                        // cannot round-trip (e.g. Kotlin trailing-lambda syntax on `.apply { }`).
                        // Strip the template result's prefix: the outermost suffix already owns
                        // the outer whitespace (it was the outermost MI before rewrite), so
                        // keeping the prefix on `built` would double the leading space.
                        if (suffixCalls.isEmpty() || !(built instanceof Expression)) {
                            return built;
                        }
                        Expression chained = ((Expression) built).withPrefix(Space.EMPTY);
                        for (J.MethodInvocation suffix : suffixCalls) {
                            J.MethodInvocation annotated = isApplyBlock(suffix) ?
                                    addApplyTodoComment(suffix) : suffix;
                            chained = annotated.withSelect(chained);
                        }
                        return chained;
                    }

                    private @Nullable J rewriteAsRebuildAssignment(J.MethodInvocation mi, Expression select,
                                                                   String mapperFqn, SetterToBuilderMapping mapping,
                                                                   ExecutionContext ctx) {
                        String builderName = mapping.builderName;
                        if (mapping == SetterToBuilderMapping.SET_DEFAULT_PROPERTY_INCLUSION &&
                                mi.getArguments().size() == 1 &&
                                !(mi.getArguments().get(0) instanceof J.Empty) &&
                                TypeUtils.isAssignableTo("com.fasterxml.jackson.annotation.JsonInclude$Include",
                                        mi.getArguments().get(0).getType())) {
                            builderName = "serializationInclusion";
                        }
                        StringBuilder chainCode = new StringBuilder("\n.").append(builderName).append("(");
                        List<Expression> chainArgs = new ArrayList<>();
                        for (Expression arg : mi.getArguments()) {
                            if (arg instanceof J.Empty) {
                                continue;
                            }
                            if (!chainArgs.isEmpty()) {
                                chainCode.append(", ");
                            }
                            chainCode.append("#{any()}");
                            chainArgs.add(arg);
                        }
                        chainCode.append(")\n.build()");

                        maybeAddImport(mapperFqn);

                        JavaParser.Builder<?, ?> parser = templateParser(mapperFqn, false, ctx);
                        String assignee = "#{any(" + mapperFqn + ")} = ";
                        List<Expression> declaredArgs = new ArrayList<>(singletonList(select));
                        declaredArgs.addAll(chainArgs);
                        List<Expression> templateArgs = new ArrayList<>(singletonList(select));
                        templateArgs.addAll(declaredArgs);
                        String rebuild = "#{any(" + mapperFqn + ")}.rebuild()";
                        J.Assignment rebuilt = builderTemplate(assignee + rebuild + chainCode, mapperFqn, parser, false)
                                .apply(getCursor(), mi.getCoordinates().replace(), templateArgs.toArray());
                        if (JSON_MAPPER.equals(mapperFqn)) {
                            return rebuilt;
                        }
                        // Jackson 2 declares `rebuild()` on JsonMapper only
                        String simpleMapperName = mapperFqn.substring(mapperFqn.lastIndexOf('.') + 1);
                        J.Assignment declared = builderTemplate(assignee + simpleMapperName + ".builder()" + chainCode,
                                mapperFqn, parser, false)
                                .apply(getCursor(), mi.getCoordinates().replace(), declaredArgs.toArray());
                        return rebuilt.withAssignment(withTypesOf(rebuilt.getAssignment(), declared.getAssignment()));
                    }
                }
        );
    }

    private static boolean isTopLevelStatement(Cursor cursor) {
        return cursor.getParentTreeCursor().getValue() instanceof J.Block;
    }

    private static @Nullable Cursor enclosingOwnerCursor(Cursor cursor, List<J.Identifier> aliasesOut) {
        Cursor c = cursor.getParentTreeCursor();
        Cursor innermostAssignment = null;
        List<J.Identifier> assignmentTargets = new ArrayList<>();
        while (true) {
            Object value = c.getValue();
            if (value instanceof J.VariableDeclarations.NamedVariable) {
                aliasesOut.addAll(assignmentTargets);
                return c;
            }
            if (value instanceof J.Assignment) {
                if (!(((J.Assignment) value).getVariable() instanceof J.Identifier)) {
                    return innermostAssignmentOwner(innermostAssignment, assignmentTargets, aliasesOut);
                }
                if (innermostAssignment == null) {
                    innermostAssignment = c;
                }
                assignmentTargets.add((J.Identifier) ((J.Assignment) value).getVariable());
            } else if (!isTransparentWrapper(value)) {
                return innermostAssignmentOwner(innermostAssignment, assignmentTargets, aliasesOut);
            }
            c = c.getParentTreeCursor();
        }
    }

    // The innermost assignment's own target is the owner; any outer chained targets alias it.
    private static @Nullable Cursor innermostAssignmentOwner(@Nullable Cursor innermostAssignment,
                                                             List<J.Identifier> assignmentTargets,
                                                             List<J.Identifier> aliasesOut) {
        if (innermostAssignment == null) {
            return null;
        }
        aliasesOut.addAll(assignmentTargets.subList(1, assignmentTargets.size()));
        return innermostAssignment;
    }

    private static J.Identifier ownerVariable(Cursor owner) {
        Object value = owner.getValue();
        if (value instanceof J.VariableDeclarations.NamedVariable) {
            return ((J.VariableDeclarations.NamedVariable) value).getName();
        }
        // enclosingOwnerCursor only returns assignments with an identifier target
        return (J.Identifier) ((J.Assignment) value).getVariable();
    }

    private static boolean isTransparentWrapper(Object tree) {
        if (tree instanceof J.Parentheses || tree instanceof J.TypeCast) {
            return true;
        }
        Class<?> c = tree.getClass();
        return c.getName().startsWith("org.openrewrite.kotlin.") &&
                ("ExpressionStatement".equals(c.getSimpleName()) || "StatementExpression".equals(c.getSimpleName()));
    }

    private static boolean isReassignableReceiver(Expression select, Cursor cursor) {
        if (select instanceof J.Identifier) {
            return isReassignableLocal((J.Identifier) select, cursor);
        }
        if (select instanceof J.FieldAccess) {
            J.FieldAccess fa = (J.FieldAccess) select;
            if (!(fa.getTarget() instanceof J.Identifier)) {
                return false;
            }
            JavaType.Variable v = fa.getName().getFieldType();
            return v != null && !v.hasFlags(Flag.Final);
        }
        return false;
    }

    private static boolean isReassignableLocal(J.Identifier ident, Cursor cursor) {
        JavaType.Variable fieldType = ident.getFieldType();
        if (fieldType != null && fieldType.hasFlags(Flag.Final)) {
            return false;
        }
        J.VariableDeclarations vd = findLocalDeclaration(ident, cursor);
        return vd != null && !vd.hasModifier(J.Modifier.Type.Final);
    }

    private static J.@Nullable VariableDeclarations findLocalDeclaration(J.Identifier ident, Cursor cursor) {
        String name = ident.getSimpleName();
        Cursor c = cursor;
        while (c != null) {
            Object v = c.getValue();
            if (v instanceof J.Block) {
                for (Statement stmt : ((J.Block) v).getStatements()) {
                    J.VariableDeclarations vd = extractVariableDeclarations(stmt);
                    if (vd == null) {
                        continue;
                    }
                    for (J.VariableDeclarations.NamedVariable nv : vd.getVariables()) {
                        if (name.equals(nv.getName().getSimpleName()) &&
                                TypeUtils.isOfType(nv.getName().getType(), ident.getType())) {
                            return vd;
                        }
                    }
                }
            }
            if (v instanceof J.MethodDeclaration) {
                for (Statement p : ((J.MethodDeclaration) v).getParameters()) {
                    if (p instanceof J.VariableDeclarations) {
                        for (J.VariableDeclarations.NamedVariable nv : ((J.VariableDeclarations) p).getVariables()) {
                            if (name.equals(nv.getName().getSimpleName())) {
                                return null;
                            }
                        }
                    }
                }
                return null;
            }
            c = c.getParent();
        }
        return null;
    }

    // Captured locals are skipped: reassigning them would break Java's effective-final requirement.
    private static @Nullable UUID reclaimableFinalLocalDeclarationId(Expression select, Cursor cursor) {
        if (!(select instanceof J.Identifier)) {
            return null;
        }
        // Kotlin models `val` as a final modifier, but the keyword cannot be dropped to make
        // the local reassignable — un-finalizing would print an invalid declaration.
        JavaSourceFile sourceFile = cursor.firstEnclosing(JavaSourceFile.class);
        if (sourceFile != null && sourceFile.getClass().getName().startsWith("org.openrewrite.kotlin.")) {
            return null;
        }
        J.Identifier ident = (J.Identifier) select;
        J.VariableDeclarations vd = findLocalDeclaration(ident, cursor);
        if (vd == null || !vd.hasModifier(J.Modifier.Type.Final)) {
            return null;
        }
        J.MethodDeclaration enclosingMethod = cursor.firstEnclosing(J.MethodDeclaration.class);
        J.Block scope = enclosingMethod != null ? enclosingMethod.getBody() :
                cursor.firstEnclosing(J.Block.class);
        if (scope == null) {
            return null;
        }
        if (isReferencedInsideCapture(scope, ident)) {
            return null;
        }
        return vd.getId();
    }

    private static boolean isReferencedInsideCapture(J.Block scope, J.Identifier target) {
        return !new JavaIsoVisitor<Set<Boolean>>() {
            @Override
            public J.Identifier visitIdentifier(J.Identifier ident, Set<Boolean> set) {
                if (!target.getSimpleName().equals(ident.getSimpleName())) {
                    return ident;
                }
                if (target.getType() != null && !TypeUtils.isOfType(ident.getType(), target.getType())) {
                    return ident;
                }
                Cursor c = getCursor().getParent();
                while (c != null && c.getValue() != scope) {
                    Object v = c.getValue();
                    if (v instanceof J.Lambda ||
                            (v instanceof J.NewClass && ((J.NewClass) v).getBody() != null)) {
                        set.add(true);
                        return ident;
                    }
                    c = c.getParent();
                }
                return ident;
            }
        }.reduce(scope, new HashSet<Boolean>()).isEmpty();
    }

    // If fold already consumed the reassignment (initializer contains a rebuild chain), `final` stays.
    private static JavaIsoVisitor<ExecutionContext> unfinalizeDeclarations(Set<UUID> declIds) {
        return new JavaIsoVisitor<ExecutionContext>() {
            @Override
            public J.VariableDeclarations visitVariableDeclarations(J.VariableDeclarations multiVariable, ExecutionContext ctx) {
                J.VariableDeclarations vd = super.visitVariableDeclarations(multiVariable, ctx);
                if (!declIds.contains(vd.getId())) {
                    return vd;
                }
                if (initializerContainsRebuild(vd)) {
                    return vd;
                }
                List<J.Modifier> modifiers = vd.getModifiers();
                if (modifiers.isEmpty() || modifiers.get(0).getType() != J.Modifier.Type.Final) {
                    // `final` is absent or not leading, so removing it can't affect the declaration's
                    // leading whitespace; just drop it wherever it appears.
                    return vd.withModifiers(ListUtils.filter(modifiers,
                            m -> m.getType() != J.Modifier.Type.Final));
                }
                // `final` leads the declaration, so carry its prefix to whatever becomes first.
                Space carry = modifiers.get(0).getPrefix();
                if (modifiers.size() == 1) {
                    return vd.getTypeExpression() == null ? vd.withModifiers(emptyList()) :
                            vd.withModifiers(emptyList()).withTypeExpression(vd.getTypeExpression().withPrefix(carry));
                }
                return vd.withModifiers(ListUtils.mapFirst(modifiers.subList(1, modifiers.size()),
                        m -> m.withPrefix(carry)));
            }
        };
    }

    private static boolean initializerContainsRebuild(J.VariableDeclarations vd) {
        for (J.VariableDeclarations.NamedVariable nv : vd.getVariables()) {
            Expression init = nv.getInitializer();
            if (init instanceof J.MethodInvocation && chainContainsRebuild((J.MethodInvocation) init)) {
                return true;
            }
        }
        return false;
    }

    private static boolean chainContainsRebuild(J.MethodInvocation mi) {
        Expression current = mi;
        while (current instanceof J.MethodInvocation) {
            J.MethodInvocation call = (J.MethodInvocation) current;
            if ("rebuild".equals(call.getName().getSimpleName())) {
                return true;
            }
            current = call.getSelect();
        }
        return false;
    }

    // Only fold when the reassignment is the immediately-following statement, so intervening reads
    // can't observe a different value after folding.
    private static JavaIsoVisitor<ExecutionContext> foldRebuildIntoInitializer() {
        return new JavaIsoVisitor<ExecutionContext>() {
            @Override
            public J.Block visitBlock(J.Block block, ExecutionContext ctx) {
                J.Block b = super.visitBlock(block, ctx);
                List<Statement> stmts = b.getStatements();
                // A fold consumes a (declaration, reassignment) pair; the reassignment can never
                // be a declaration, so pairs never overlap. Each statement is therefore the head
                // of a fold, the tail dropped by the fold at the previous index, or left as-is.
                return b.withStatements(ListUtils.map(stmts, (i, s) -> {
                    if (i > 0 && tryFoldPair(stmts.get(i - 1), s) != null) {
                        return null;
                    }
                    Statement folded = i + 1 < stmts.size() ? tryFoldPair(s, stmts.get(i + 1)) : null;
                    return folded != null ? folded : s;
                }));
            }
        };
    }

    private static @Nullable Statement tryFoldPair(Statement declStmt, Statement reassignStmt) {
        J.VariableDeclarations vd = extractVariableDeclarations(declStmt);
        if (vd == null || vd.getVariables().size() != 1) {
            return null;
        }
        J.VariableDeclarations.NamedVariable nv = vd.getVariables().get(0);
        Expression initializer = nv.getInitializer();
        if (initializer == null) {
            return null;
        }
        // Only fold initializers that can act as a method-call select without parentheses;
        // e.g. a ternary used as select would change precedence and no longer compile.
        if (!(initializer instanceof J.MethodInvocation || initializer instanceof J.NewClass ||
                initializer instanceof J.Identifier || initializer instanceof J.FieldAccess ||
                initializer instanceof J.ArrayAccess || initializer instanceof J.Parentheses)) {
            return null;
        }
        RebuildParts reb = tryParseRebuildAssignment(reassignStmt);
        if (reb == null || !(reb.lhs instanceof J.Identifier)) {
            return null;
        }
        J.Identifier lhs = (J.Identifier) reb.lhs;
        if (!nv.getName().getSimpleName().equals(lhs.getSimpleName()) ||
                !TypeUtils.isOfType(nv.getName().getType(), lhs.getType())) {
            return null;
        }
        // Drop the reassignment's outer prefix; the initializer's own prefix owns the `=` gap.
        Expression newSelect = reb.rebuildCall.withSelect(initializer);
        for (J.MethodInvocation chainCall : reb.chainCalls) {
            newSelect = chainCall.withSelect(newSelect);
        }
        J.MethodInvocation newBuild = reb.buildCall.withSelect(newSelect).withPrefix(Space.EMPTY);
        if (declStmt instanceof J.VariableDeclarations) {
            return vd.withVariables(singletonList(nv.withInitializer(newBuild)));
        }
        return null;
    }

    private static JavaIsoVisitor<ExecutionContext> coalesceRebuildAssignments() {
        return new JavaIsoVisitor<ExecutionContext>() {
            @Override
            public J.Block visitBlock(J.Block block, ExecutionContext ctx) {
                J.Block b = super.visitBlock(block, ctx);
                List<Statement> stmts = b.getStatements();
                if (stmts.size() < 2) {
                    return b;
                }
                List<Statement> merged = new ArrayList<>(stmts.size());
                boolean changed = false;
                int i = 0;
                while (i < stmts.size()) {
                    RebuildParts head = tryParseRebuildAssignment(stmts.get(i));
                    if (head == null) {
                        merged.add(stmts.get(i));
                        i++;
                        continue;
                    }
                    List<J.MethodInvocation> allChainCalls = new ArrayList<>(head.chainCalls);
                    int j = i + 1;
                    while (j < stmts.size()) {
                        RebuildParts next = tryParseRebuildAssignment(stmts.get(j));
                        if (next == null || !SemanticallyEqual.areEqual(head.lhs, next.lhs)) {
                            break;
                        }
                        allChainCalls.addAll(next.chainCalls);
                        j++;
                    }
                    if (j == i + 1) {
                        merged.add(stmts.get(i));
                        i++;
                        continue;
                    }
                    Statement coalesced = rebuildCoalescedAssignment(head, allChainCalls);
                    merged.add(coalesced);
                    changed = true;
                    i = j;
                }
                return changed ? b.withStatements(merged) : b;
            }
        };
    }

    private static class RebuildParts {
        final J.Assignment assignment;
        final Expression lhs;
        final J.MethodInvocation buildCall;
        final J.MethodInvocation rebuildCall;
        final List<J.MethodInvocation> chainCalls;

        RebuildParts(J.Assignment assignment, Expression lhs, J.MethodInvocation buildCall,
                     J.MethodInvocation rebuildCall, List<J.MethodInvocation> chainCalls) {
            this.assignment = assignment;
            this.lhs = lhs;
            this.buildCall = buildCall;
            this.rebuildCall = rebuildCall;
            this.chainCalls = chainCalls;
        }
    }

    private static @Nullable RebuildParts tryParseRebuildAssignment(Statement stmt) {
        if (!(stmt instanceof J.Assignment)) {
            return null;
        }
        J.Assignment assignment = (J.Assignment) stmt;
        if (!(assignment.getAssignment() instanceof J.MethodInvocation)) {
            return null;
        }
        J.MethodInvocation buildCall = (J.MethodInvocation) assignment.getAssignment();
        if (!"build".equals(buildCall.getName().getSimpleName())) {
            return null;
        }
        List<J.MethodInvocation> chainCalls = new ArrayList<>();
        Expression current = buildCall.getSelect();
        while (current instanceof J.MethodInvocation) {
            J.MethodInvocation mi = (J.MethodInvocation) current;
            if ("rebuild".equals(mi.getName().getSimpleName())) {
                reverse(chainCalls);
                return new RebuildParts(assignment, assignment.getVariable(), buildCall, mi, chainCalls);
            }
            chainCalls.add(mi);
            current = mi.getSelect();
        }
        return null;
    }

    private static Statement rebuildCoalescedAssignment(RebuildParts head, List<J.MethodInvocation> allChainCalls) {
        Expression newSelect = head.rebuildCall;
        for (J.MethodInvocation chainCall : allChainCalls) {
            newSelect = chainCall.withSelect(newSelect);
        }
        J.MethodInvocation newBuild = head.buildCall.withSelect(newSelect);
        return head.assignment.withAssignment(newBuild);
    }

    /**
     * Returns the FQN of the mapper type matched by the given new class, or null if none match.
     */
    private static @Nullable String matchingMapperFqn(J.NewClass nc) {
        for (Map.Entry<MethodMatcher, String> entry : MAPPER_CTORS.entrySet()) {
            if (entry.getKey().matches(nc)) {
                return entry.getValue();
            }
        }
        JavaType.Method constructor = nc.getConstructorType();
        return constructor != null && factoryArgument(nc) != null ?
                constructor.getDeclaringType().getFullyQualifiedName() : null;
    }

    /**
     * The factory of a mapper constructed with one, as in {@code new YAMLMapper(factory)}.
     */
    static @Nullable Expression factoryArgument(J.NewClass nc) {
        JavaType.Method constructor = nc.getConstructorType();
        if (constructor == null || constructor.getParameterTypes().size() != 1 ||
            !ALL_MAPPERS.contains(constructor.getDeclaringType().getFullyQualifiedName()) ||
            !TypeUtils.isAssignableTo(JSON_FACTORY, constructor.getParameterTypes().get(0))) {
            return null;
        }
        return nc.getArguments().get(0);
    }

    /**
     * Returns the FQN of the mapper type that the given type is assignable to, or null if none match.
     */
    private static @Nullable String matchingMapperType(@Nullable JavaType type) {
        if (type == null) {
            return null;
        }
        for (String mapper : ALL_MAPPERS) {
            if (TypeUtils.isAssignableTo(mapper, type)) {
                return mapper;
            }
        }
        return null;
    }

    /**
     * Walk the select chain of a method invocation to find a fluent chain rooted at either
     * a format-aligned mapper constructor (e.g. {@code new JsonMapper()}) or a known factory
     * call (e.g. the Kotlin {@code jacksonObjectMapper()} extension function). Returns the
     * chain calls in chain order (excluding the root) and sets {@code mapperFqnHolder[0]} to
     * the matched mapper FQN; sets {@code mapperFqnHolder[1]} to a non-null builder entry
     * expression (e.g. {@code "jacksonMapperBuilder()"}) when the rewritten output should use
     * a different builder entry than {@code SimpleName.builder()}. Returns {@code null} if
     * the chain is not rooted at a recognized mapper.
     */
    private static @Nullable List<J.MethodInvocation> collectFluentChain(J.MethodInvocation mi, String[] mapperFqnHolder,
                                                                          boolean importsJacksonObjectMapper) {
        List<J.MethodInvocation> calls = new ArrayList<>();
        Expression current = mi;
        while (current instanceof J.MethodInvocation) {
            calls.add((J.MethodInvocation) current);
            current = ((J.MethodInvocation) current).getSelect();
        }
        if (current instanceof J.NewClass) {
            String mapperFqn = matchingMapperFqn((J.NewClass) current);
            if (mapperFqn != null) {
                mapperFqnHolder[0] = mapperFqn;
                reverse(calls);
                return calls;
            }
        }
        // Kotlin: chains rooted at the top-level extension function jacksonObjectMapper().
        // The factory call itself is the last element added to `calls` (it has no select).
        if (current == null && !calls.isEmpty()) {
            J.MethodInvocation rootCandidate = calls.get(calls.size() - 1);
            if (isJacksonObjectMapperFactory(rootCandidate, importsJacksonObjectMapper)) {
                calls.remove(calls.size() - 1);
                mapperFqnHolder[0] = JSON_MAPPER;
                mapperFqnHolder[1] = JACKSON_MAPPER_BUILDER_NAME + "()";
                reverse(calls);
                return calls;
            }
        }
        return null;
    }

    /**
     * Detect a top-level call to {@code com.fasterxml.jackson.module.kotlin.jacksonObjectMapper()}.
     * Uses {@link MethodMatcher} when the call has resolved type info. When type attribution is
     * partial (e.g. the parser is using a type table without the backing jar), falls back to a
     * structural check: no select, no args, simple name matches, and the enclosing compilation
     * unit imports the function.
     */
    private static boolean isJacksonObjectMapperFactory(J.MethodInvocation mi, boolean importsJacksonObjectMapper) {
        if (JACKSON_OBJECT_MAPPER_MATCHER.matches(mi)) {
            return true;
        }
        if (mi.getSelect() != null || !mi.getArguments().isEmpty() && !(mi.getArguments().get(0) instanceof J.Empty)) {
            return false;
        }
        if (!JACKSON_OBJECT_MAPPER_NAME.equals(mi.getName().getSimpleName())) {
            return false;
        }
        JavaType.Method methodType = mi.getMethodType();
        if (methodType != null && methodType.getDeclaringType() != null &&
                KOTLIN_EXTENSIONS_FQN.equals(methodType.getDeclaringType().getFullyQualifiedName())) {
            return true;
        }
        return importsJacksonObjectMapper;
    }

    private static JavaTemplate builderTemplate(String code, String mapperFqn, JavaParser.Builder<?, ?> parser,
                                                boolean kotlinFactory) {
        JavaTemplate.Builder template = JavaTemplate.builder(code)
                .imports(mapperFqn, JSON_INCLUDE, BASIC_POLYMORPHIC_TYPE_VALIDATOR)
                .javaParser(parser);
        return (kotlinFactory ? template.staticImports(JACKSON_MAPPER_BUILDER_FQN) : template).build();
    }

    /**
     * Gives each call of {@code chain} the type of its namesake in {@code declared}, the same chain without the calls
     * Jackson 2 doesn't declare. Javac types no call after an undeclared one, and later recipes match them by type.
     */
    private static Expression withTypesOf(Expression chain, @Nullable Expression declared) {
        if (!(chain instanceof J.MethodInvocation)) {
            return chain;
        }
        J.MethodInvocation call = (J.MethodInvocation) chain;
        boolean namesake = declared instanceof J.MethodInvocation &&
                call.getSimpleName().equals(((J.MethodInvocation) declared).getSimpleName());
        Expression select = call.getSelect();
        if (select != null) {
            Expression declaredSelect = namesake ? ((J.MethodInvocation) declared).getSelect() : declared;
            call = call.withSelect(withTypesOf(select, declaredSelect));
        }
        if (!namesake) {
            return call;
        }
        JavaType.Method type = ((J.MethodInvocation) declared).getMethodType();
        return call.withName(call.getName().withType(type)).withMethodType(type);
    }

    static JavaParser.Builder<?, ?> templateParser(String mapperFqn, boolean kotlinFactory,
                                                           ExecutionContext ctx) {
        List<String> classpath = new ArrayList<>(
                Arrays.asList("jackson-annotations-2", "jackson-core-2", "jackson-databind-2"));
        if (mapperFqn.startsWith(DATAFORMAT_PACKAGE)) {
            int start = DATAFORMAT_PACKAGE.length();
            classpath.add("jackson-dataformat-" + mapperFqn.substring(start, mapperFqn.indexOf('.', start)) + "-2");
        }
        if (kotlinFactory) {
            classpath.add("jackson-module-kotlin-2");
        }
        return JavaParser.fromJavaVersion().classpathFromResources(ctx, classpath.toArray(new String[0]));
    }

    /**
     * True if {@code call} is a Kotlin scope function {@code .apply { ... }} invocation
     * (single-argument lambda). Does not inspect the body — used to decide whether a
     * preserved suffix call warrants a semantic-shift TODO comment.
     */
    private static boolean isApplyBlock(J.MethodInvocation call) {
        return "apply".equals(call.getName().getSimpleName()) &&
                call.getArguments().size() == 1 &&
                call.getArguments().get(0) instanceof J.Lambda;
    }

    /**
     * True if the method invocation is definitively a call on the mapper receiver inside a
     * Kotlin {@code .apply { ... }} block. Uses two signals: an explicit {@code this.} select
     * (always the receiver in apply scope), or resolved method type info declaring an
     * ObjectMapper subtype. Returns {@code false} for ambiguous calls (null select, no type
     * info) like {@code println()} which can't be distinguished from implicit-receiver setter
     * calls without type attribution.
     */
    private static boolean isMapperReceiverCall(J.MethodInvocation mi) {
        Expression select = mi.getSelect();
        if (select != null) {
            if (select instanceof J.Identifier && "this".equals(((J.Identifier) select).getSimpleName())) {
                return true;
            }
            Class<?> c = select.getClass();
            return "This".equals(c.getSimpleName()) && c.getName().startsWith("org.openrewrite.kotlin.");
        }
        JavaType.Method methodType = mi.getMethodType();
        if (methodType != null) {
            return matchingMapperType(methodType.getDeclaringType()) != null;
        }
        return false;
    }

    /**
     * Attach TODO comments before a preserved {@code .apply { ... }} suffix call, providing
     * per-setter migration guidance for any recognized setter calls remaining in the block.
     * <p>
     * For setters with a simple builder rename, shows {@code setX -> builderX}. For special
     * cases like {@code setDefaultPropertyInclusion} whose builder equivalent has a different
     * signature, describes the final Jackson 3 form. For unrecognized setters, links to the
     * official migration guide. If the block contains no setter calls (e.g. only
     * {@code println}), no comment is added.
     * <p>
     * Comments are placed in the whitespace after the select (i.e. between the previous call
     * and the {@code .}) so they render on their own lines directly above {@code .apply}.
     */
    private static J.MethodInvocation addApplyTodoComment(J.MethodInvocation apply) {
        if (!(apply.getArguments().get(0) instanceof J.Lambda)) {
            return apply;
        }
        J.Lambda lambda = (J.Lambda) apply.getArguments().get(0);
        if (!(lambda.getBody() instanceof J.Block)) {
            return apply;
        }
        J.Block body = (J.Block) lambda.getBody();

        // Scan the remaining apply body for setter calls that need migration guidance.
        // Uses isMapperReceiverCall to distinguish mapper methods (explicit this or type-
        // attributed) from unrelated calls like println() that happen to share null select.
        List<String> guidanceLines = new ArrayList<>();
        boolean hasUnrecognized = false;
        for (Statement stmt : body.getStatements()) {
            J.MethodInvocation mi = extractMethodInvocation(stmt);
            if (mi == null || !isMapperReceiverCall(mi)) {
                continue;
            }
            SetterToBuilderMapping mapping = SetterToBuilderMapping.fromSetter(mi.getName().getSimpleName());
            if (mapping == null) {
                hasUnrecognized = true;
                continue;
            }
            if (mapping == SetterToBuilderMapping.SET_DEFAULT_PROPERTY_INCLUSION ||
                    mapping == SetterToBuilderMapping.SET_SERIALIZATION_INCLUSION) {
                guidanceLines.add(String.format("   `%s` -> `changeDefaultPropertyInclusion" +
                                " { incl -> incl.withValueInclusion(...).withContentInclusion(...) }`",
                        mapping.setterName));
            } else if (!mapping.setterName.equals(mapping.builderName)) {
                guidanceLines.add(String.format("   `%s` -> `%s`", mapping.setterName, mapping.builderName));
            } else {
                guidanceLines.add(String.format("   `%s`", mapping.setterName));
            }
        }

        if (guidanceLines.isEmpty() && !hasUnrecognized) {
            return apply;
        }

        JRightPadded<Expression> selectPad = apply.getPadding().getSelect();
        if (selectPad == null) {
            return apply;
        }
        Space after = selectPad.getAfter();

        // Dedup: skip if a TODO comment is already present
        for (Comment existing : after.getComments()) {
            if (existing instanceof TextComment &&
                    ((TextComment) existing).getText().trim().startsWith("TODO")) {
                return apply;
            }
        }

        String indent = after.getWhitespace();
        List<Comment> newComments = new ArrayList<>(after.getComments());
        if (!guidanceLines.isEmpty()) {
            newComments.add(new TextComment(false,
                    " TODO Move these setters into the builder chain above:", indent, Markers.EMPTY));
            for (String line : guidanceLines) {
                newComments.add(new TextComment(false, line, indent, Markers.EMPTY));
            }
        } else {
            newComments.add(new TextComment(false,
                    " TODO Migrate setter calls below into the builder chain above.", indent, Markers.EMPTY));
        }
        newComments.add(new TextComment(false,
                " See " + JACKSON_3_MIGRATION_GUIDE, indent, Markers.EMPTY));

        Space newAfter = after.withComments(newComments);
        return apply.getPadding().withSelect(selectPad.withAfter(newAfter));
    }

    /**
     * Result of partially extracting setter calls from a Kotlin {@code .apply { ... }} block.
     * Contains the setters that were extracted (for folding into the builder chain) and,
     * if the block was only partially extracted, a modified apply block retaining the
     * remaining statements.
     */
    private static class ApplyBlockResult {
        final List<J.MethodInvocation> extractedSetters;
        // null when all statements were extracted (fully unwrapped)
        final J.MethodInvocation remainingApply;

        ApplyBlockResult(List<J.MethodInvocation> extractedSetters, J.MethodInvocation remainingApply) {
            this.extractedSetters = extractedSetters;
            this.remainingApply = remainingApply;
        }
    }

    /**
     * If {@code call} is a Kotlin scope function {@code .apply { ... }}, extract recognized
     * setter calls from the front of its body until the first non-movable statement is hit
     * (variable declarations, control flow, calls on something other than the implicit
     * receiver, unknown setters, or non-setter expressions like {@code println}).
     * <p>
     * Returns {@code null} if the call is not an apply block or no setters could be extracted.
     * When all statements are extracted, {@link ApplyBlockResult#remainingApply} is {@code null}.
     * When only a prefix was extracted, {@code remainingApply} contains the modified apply
     * block with the extracted statements removed.
     */
    private static @Nullable ApplyBlockResult tryUnwrapApplyBlock(J.MethodInvocation call) {
        if (!"apply".equals(call.getName().getSimpleName()) ||
                call.getArguments().size() != 1 ||
                !(call.getArguments().get(0) instanceof J.Lambda)) {
            return null;
        }
        J.Lambda lambda = (J.Lambda) call.getArguments().get(0);
        if (!(lambda.getBody() instanceof J.Block)) {
            return null;
        }
        J.Block body = (J.Block) lambda.getBody();
        if (body.getStatements().isEmpty()) {
            return null;
        }
        List<J.MethodInvocation> extracted = new ArrayList<>();
        List<Statement> remaining = new ArrayList<>();
        boolean hitNonSetter = false;
        for (Statement stmt : body.getStatements()) {
            if (!hitNonSetter) {
                if (isSimpleExpressionStatement(stmt)) {
                    J.MethodInvocation mi = extractMethodInvocation(stmt);
                    if (mi != null && isImplicitOrThisSelect(mi.getSelect()) &&
                            SetterToBuilderMapping.fromSetter(mi.getName().getSimpleName()) != null) {
                        extracted.add(mi);
                        continue;
                    }
                }
                hitNonSetter = true;
            }
            remaining.add(stmt);
        }
        if (extracted.isEmpty()) {
            return null;
        }
        if (remaining.isEmpty()) {
            return new ApplyBlockResult(extracted, null);
        }
        J.Block remainingBody = body.withStatements(remaining);
        J.Lambda remainingLambda = lambda.withBody(remainingBody);
        J.MethodInvocation remainingApply = call.withArguments(singletonList(remainingLambda));
        return new ApplyBlockResult(extracted, remainingApply);
    }

    /**
     * True if {@code select} is either {@code null} (implicit receiver) or a reference
     * to {@code this}. Accepts both Java's {@code J.Identifier} named {@code "this"}
     * and Kotlin's {@code K.This} (matched by class name to avoid a direct dependency
     * on {@code rewrite-kotlin}).
     */
    private static boolean isImplicitOrThisSelect(@Nullable Expression select) {
        if (select == null) {
            return true;
        }
        if (select instanceof J.Identifier && "this".equals(((J.Identifier) select).getSimpleName())) {
            return true;
        }
        Class<?> c = select.getClass();
        return "This".equals(c.getSimpleName()) && c.getName().startsWith("org.openrewrite.kotlin.");
    }

    /**
     * True if {@code stmt} is a Java method-invocation statement or a Kotlin
     * {@code K.ExpressionStatement} wrapping one. Used to reject variable declarations
     * and control-flow statements inside lambda bodies we would otherwise unwrap.
     * Matches {@code K.ExpressionStatement} by class name so {@code rewrite-kotlin}
     * stays a runtime-only dependency.
     */
    private static boolean isSimpleExpressionStatement(Statement stmt) {
        if (stmt instanceof J.MethodInvocation) {
            return true;
        }
        Class<?> c = stmt.getClass();
        return "ExpressionStatement".equals(c.getSimpleName()) &&
                c.getName().startsWith("org.openrewrite.kotlin.");
    }

    /**
     * Extract {@link J.VariableDeclarations} from a statement, handling both Java
     * (where the statement IS a {@code J.VariableDeclarations}) and Kotlin
     * (where {@code K.Property} wraps {@code J.VariableDeclarations}).
     */
    private static J.@Nullable VariableDeclarations extractVariableDeclarations(Statement stmt) {
        if (stmt instanceof J.VariableDeclarations) {
            return (J.VariableDeclarations) stmt;
        }
        J.VariableDeclarations[] found = new J.VariableDeclarations[1];
        new JavaIsoVisitor<Integer>() {
            @Override
            public J.VariableDeclarations visitVariableDeclarations(J.VariableDeclarations vd, Integer i) {
                if (found[0] == null) {
                    found[0] = vd;
                }
                return vd;
            }
        }.visit(stmt, 0);
        return found[0];
    }

    /**
     * Extract {@link J.MethodInvocation} from a statement, handling both Java
     * (where the statement IS a {@code J.MethodInvocation}) and Kotlin
     * (where {@code K.ExpressionStatement} wraps {@code J.MethodInvocation}).
     */
    private static J.@Nullable MethodInvocation extractMethodInvocation(Statement stmt) {
        if (stmt instanceof J.MethodInvocation) {
            return (J.MethodInvocation) stmt;
        }
        J.MethodInvocation[] found = new J.MethodInvocation[1];
        new JavaIsoVisitor<Integer>() {
            @Override
            public J.MethodInvocation visitMethodInvocation(J.MethodInvocation mi, Integer i) {
                if (found[0] == null) {
                    found[0] = mi;
                }
                return mi;
            }
        }.visit(stmt, 0);
        return found[0];
    }

    /**
     * Inline a variable declaration into a following return statement, handling both
     * Java and Kotlin wrapper types ({@code K.Property}, {@code K.Return}).
     */
    private static JavaIsoVisitor<ExecutionContext> inlineWrappedVariable() {
        return new JavaIsoVisitor<ExecutionContext>() {
            @Override
            public J.Block visitBlock(J.Block block, ExecutionContext ctx) {
                J.Block b = super.visitBlock(block, ctx);
                List<Statement> stmts = b.getStatements();
                if (stmts.size() < 2) {
                    return b;
                }

                Statement secondLast = stmts.get(stmts.size() - 2);
                J.VariableDeclarations vd = extractVariableDeclarations(secondLast);
                if (vd == null || vd.getVariables().size() != 1) {
                    return b;
                }

                J.VariableDeclarations.NamedVariable nv = vd.getVariables().get(0);
                Expression init = nv.getInitializer();
                if (init == null) {
                    return b;
                }

                // Use a mini-visitor to modify the inner J.Return inside K.Return (or J.Return directly)
                Statement last = stmts.get(stmts.size() - 1);
                boolean[] inlined = {false};
                Space declPrefix = secondLast.getPrefix();
                Statement newLast = (Statement) new JavaVisitor<ExecutionContext>() {
                    @Override
                    public J visitReturn(J.Return ret, ExecutionContext ctx) {
                        if (ret.getExpression() instanceof J.Identifier &&
                                ((J.Identifier) ret.getExpression()).getSimpleName().equals(nv.getName().getSimpleName()) &&
                                TypeUtils.isOfType(ret.getExpression().getType(), nv.getName().getType())) {
                            inlined[0] = true;
                            return ret
                                    .withExpression(init.withPrefix(ret.getExpression().getPrefix()))
                                    .withPrefix(declPrefix.withComments(
                                            ListUtils.concatAll(declPrefix.getComments(), ret.getComments())));
                        }
                        return ret;
                    }
                }.visitNonNull(last, ctx, getCursor());

                if (inlined[0]) {
                    return b.withStatements(ListUtils.map(stmts, (i, s) -> {
                        if (i == stmts.size() - 2) {
                            return null;
                        }
                        if (i == stmts.size() - 1) {
                            return newLast;
                        }
                        return s;
                    }));
                }
                return b;
            }
        };
    }

    /**
     * Move statements identified by {@code movableIds} to just before the mapper's
     * containing statement, so a folded builder chain resolves them lexically.
     */
    private static JavaIsoVisitor<ExecutionContext> relocateBeforeMapper(
            Statement mapperStmt, List<Statement> movableStmts) {
        // Match by ID: doAfterVisit runs later, after the block has been rebuilt, so the
        // Statement instances collected earlier are no longer reference-equal to the ones here.
        UUID mapperStmtId = mapperStmt.getId();
        Set<UUID> movableIds = new HashSet<>();
        for (Statement m : movableStmts) {
            movableIds.add(m.getId());
        }
        return new JavaIsoVisitor<ExecutionContext>() {
            @Override
            public J.Block visitBlock(J.Block block, ExecutionContext ctx) {
                J.Block b = super.visitBlock(block, ctx);
                List<Statement> stmts = b.getStatements();

                int mapperIdx = -1;
                for (int i = 0; i < stmts.size(); i++) {
                    if (mapperStmtId.equals(stmts.get(i).getId())) {
                        mapperIdx = i;
                        break;
                    }
                }
                if (mapperIdx < 0) {
                    return b;
                }

                List<Integer> movableIdxs = new ArrayList<>();
                for (int i = mapperIdx + 1; i < stmts.size(); i++) {
                    if (movableIds.contains(stmts.get(i).getId())) {
                        movableIdxs.add(i);
                    }
                }
                if (movableIdxs.isEmpty()) {
                    return b;
                }

                List<Statement> newStmts = new ArrayList<>(stmts.size());
                for (int i = 0; i < mapperIdx; i++) {
                    newStmts.add(stmts.get(i));
                }
                for (int idx : movableIdxs) {
                    newStmts.add(stmts.get(idx));
                }
                newStmts.add(stmts.get(mapperIdx));
                Set<Integer> moved = new HashSet<>(movableIdxs);
                for (int i = mapperIdx + 1; i < stmts.size(); i++) {
                    if (!moved.contains(i)) {
                        newStmts.add(stmts.get(i));
                    }
                }
                return b.withStatements(newStmts);
            }
        };
    }

    /**
     * Remove empty non-static {@link J.Block} statements (e.g. Kotlin init blocks
     * that became empty after setter removal).
     */
    private static JavaIsoVisitor<ExecutionContext> removeEmptyInitBlocks() {
        return new JavaIsoVisitor<ExecutionContext>() {
            @Override
            public J.Block visitBlock(J.Block block, ExecutionContext ctx) {
                J.Block b = super.visitBlock(block, ctx);
                if (b.getStatements().stream().anyMatch(s ->
                        s instanceof J.Block && ((J.Block) s).getStatements().isEmpty())) {
                    b = b.withStatements(ListUtils.filter(b.getStatements(), s ->
                            !(s instanceof J.Block && ((J.Block) s).getStatements().isEmpty())));
                }
                return b;
            }
        };
    }

    /**
     * Appends a single builder method call to the template string.
     */
    private static void appendBuilderCall(J.MethodInvocation mi, SetterToBuilderMapping mapping,
                                           StringBuilder templateCode, List<Expression> templateArgs) {
        String builderName = mapping.builderName;
        // Jackson 2 MapperBuilder does not have defaultPropertyInclusion(Include), only
        // serializationInclusion(Include). Use serializationInclusion here so the template
        // resolves against the Jackson 2 classpath; UpdateSerializationInclusionConfiguration
        // (running after) converts it to changeDefaultPropertyInclusion.
        if (mapping == SetterToBuilderMapping.SET_DEFAULT_PROPERTY_INCLUSION &&
                mi.getArguments().size() == 1 &&
                !(mi.getArguments().get(0) instanceof J.Empty) &&
                TypeUtils.isAssignableTo("com.fasterxml.jackson.annotation.JsonInclude$Include",
                        mi.getArguments().get(0).getType())) {
            builderName = "serializationInclusion";
        }
        appendComments(mi.getPrefix().getComments(), templateCode);
        appendComments(mi.getName().getPrefix().getComments(), templateCode);
        if (mi.getPadding().getSelect() != null) {
            appendComments(mi.getPadding().getSelect().getAfter().getComments(), templateCode);
        }
        templateCode.append("\n.").append(builderName).append("(");
        boolean first = true;
        if (mapping == SetterToBuilderMapping.ENABLE_DEFAULT_TYPING ||
                mapping == SetterToBuilderMapping.ENABLE_DEFAULT_TYPING_AS_PROPERTY) {
            templateCode.append("BasicPolymorphicTypeValidator.builder().allowIfSubType(Object.class).build()");
            first = false;
        }
        for (Expression arg : mi.getArguments()) {
            if (arg instanceof J.Empty) {
                continue;
            }
            if (!first) {
                templateCode.append(", ");
            }
            first = false;
            templateCode.append("#{any()}");
            templateArgs.add(arg);
        }
        templateCode.append(")");
    }

    private static void appendComments(List<Comment> comments, StringBuilder templateCode) {
        for (Comment comment : comments) {
            if (comment instanceof TextComment) {
                TextComment tc = (TextComment) comment;
                if (tc.isMultiline()) {
                    templateCode.append("\n/*").append(tc.getText()).append("*/");
                } else {
                    // Leading space before // so the auto-formatter indents the comment line
                    templateCode.append("\n //").append(tc.getText());
                }
            }
        }
    }
}
