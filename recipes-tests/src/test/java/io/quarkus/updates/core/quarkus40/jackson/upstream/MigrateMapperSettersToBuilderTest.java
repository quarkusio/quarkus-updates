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

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openrewrite.DocumentExample;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.Issue;
import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.JavaParser;
import org.openrewrite.java.tree.J;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;
import org.openrewrite.test.TypeValidation;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.openrewrite.java.Assertions.java;

class MigrateMapperSettersToBuilderTest implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(new MigrateMapperSettersToBuilder())
          .parser(JavaParser.fromJavaVersion()
            .classpath("jackson-core", "jackson-databind", "jackson-annotations"));
    }

    @DocumentExample
    @Test
    void allSettersMigratedToBuilder() {
        rewriteRun(
          java(
            """
              import com.fasterxml.jackson.annotation.JsonAutoDetect;
              import com.fasterxml.jackson.annotation.JsonInclude;
              import com.fasterxml.jackson.annotation.JsonSetter;
              import com.fasterxml.jackson.annotation.PropertyAccessor;
              import com.fasterxml.jackson.core.Base64Variants;
              import com.fasterxml.jackson.core.PrettyPrinter;
              import com.fasterxml.jackson.databind.AnnotationIntrospector;
              import com.fasterxml.jackson.databind.DeserializationFeature;
              import com.fasterxml.jackson.databind.InjectableValues;
              import com.fasterxml.jackson.databind.MapperFeature;
              import com.fasterxml.jackson.databind.Module;
              import com.fasterxml.jackson.databind.ObjectMapper;
              import com.fasterxml.jackson.databind.PropertyNamingStrategy;
              import com.fasterxml.jackson.databind.SerializationFeature;
              import com.fasterxml.jackson.databind.cfg.CacheProvider;
              import com.fasterxml.jackson.databind.cfg.ConstructorDetector;
              import com.fasterxml.jackson.databind.cfg.ContextAttributes;
              import com.fasterxml.jackson.databind.cfg.HandlerInstantiator;
              import com.fasterxml.jackson.databind.deser.DeserializationProblemHandler;
              import com.fasterxml.jackson.databind.introspect.AccessorNamingStrategy;
              import com.fasterxml.jackson.databind.json.JsonMapper;
              import com.fasterxml.jackson.databind.jsontype.PolymorphicTypeValidator;
              import com.fasterxml.jackson.databind.jsontype.SubtypeResolver;
              import com.fasterxml.jackson.databind.jsontype.TypeResolverBuilder;
              import com.fasterxml.jackson.databind.node.JsonNodeFactory;
              import com.fasterxml.jackson.databind.ser.FilterProvider;
              import com.fasterxml.jackson.databind.ser.SerializerFactory;
              import com.fasterxml.jackson.databind.type.TypeFactory;

              import java.text.SimpleDateFormat;
              import java.util.Locale;
              import java.util.TimeZone;

              class A {
                  JsonMapper create(
                          Module module,
                          DeserializationProblemHandler handler,
                          PolymorphicTypeValidator validator,
                          TypeResolverBuilder<?> typeResolver,
                          FilterProvider filterProvider,
                          SerializerFactory serializerFactory,
                          PrettyPrinter prettyPrinter,
                          InjectableValues injectableValues,
                          ConstructorDetector constructorDetector,
                          CacheProvider cacheProvider,
                          AnnotationIntrospector introspector,
                          SubtypeResolver subtypeResolver,
                          HandlerInstantiator handlerInstantiator,
                          PropertyNamingStrategy namingStrategy,
                          AccessorNamingStrategy.Provider accessorNaming,
                          ContextAttributes attributes
                  ) {
                      JsonMapper mapper = new JsonMapper();
                      mapper.configure(MapperFeature.AUTO_DETECT_FIELDS, true);
                      mapper.disable(SerializationFeature.INDENT_OUTPUT);
                      mapper.enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                      mapper.registerModule(module);
                      mapper.registerModules(module);
                      mapper.findAndRegisterModules();
                      mapper.addMixIn(Object.class, Comparable.class);
                      mapper.registerSubtypes(Object.class);
                      mapper.addHandler(handler);
                      mapper.clearProblemHandlers();
                      mapper.activateDefaultTyping(validator);
                      mapper.activateDefaultTypingAsProperty(validator, ObjectMapper.DefaultTyping.NON_FINAL, "@type");
                      mapper.deactivateDefaultTyping();
                      mapper.setDefaultTyping(typeResolver);
                      mapper.setFilterProvider(filterProvider);
                      mapper.setSerializerFactory(serializerFactory);
                      mapper.setDefaultPrettyPrinter(prettyPrinter);
                      mapper.setInjectableValues(injectableValues);
                      mapper.setNodeFactory(JsonNodeFactory.instance);
                      mapper.setConstructorDetector(constructorDetector);
                      mapper.setCacheProvider(cacheProvider);
                      mapper.setAnnotationIntrospector(introspector);
                      mapper.setTypeFactory(TypeFactory.defaultInstance());
                      mapper.setSubtypeResolver(subtypeResolver);
                      mapper.setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
                      mapper.setHandlerInstantiator(handlerInstantiator);
                      mapper.setPropertyNamingStrategy(namingStrategy);
                      mapper.setAccessorNaming(accessorNaming);
                      mapper.setPolymorphicTypeValidator(validator);
                      mapper.setDateFormat(new SimpleDateFormat("yyyy-MM-dd"));
                      mapper.setTimeZone(TimeZone.getDefault());
                      mapper.setLocale(Locale.US);
                      mapper.setBase64Variant(Base64Variants.MIME);
                      mapper.setDefaultAttributes(attributes);
                      mapper.setDefaultPropertyInclusion(JsonInclude.Value.empty());
                      mapper.setDefaultSetterInfo(JsonSetter.Value.empty());
                      mapper.setDefaultMergeable(Boolean.TRUE);
                      mapper.setDefaultLeniency(Boolean.TRUE);
                      return mapper;
                  }
              }
              """,
            """
              import com.fasterxml.jackson.annotation.JsonAutoDetect;
              import com.fasterxml.jackson.annotation.JsonInclude;
              import com.fasterxml.jackson.annotation.JsonSetter;
              import com.fasterxml.jackson.annotation.PropertyAccessor;
              import com.fasterxml.jackson.core.Base64Variants;
              import com.fasterxml.jackson.core.PrettyPrinter;
              import com.fasterxml.jackson.databind.AnnotationIntrospector;
              import com.fasterxml.jackson.databind.DeserializationFeature;
              import com.fasterxml.jackson.databind.InjectableValues;
              import com.fasterxml.jackson.databind.MapperFeature;
              import com.fasterxml.jackson.databind.Module;
              import com.fasterxml.jackson.databind.ObjectMapper;
              import com.fasterxml.jackson.databind.PropertyNamingStrategy;
              import com.fasterxml.jackson.databind.SerializationFeature;
              import com.fasterxml.jackson.databind.cfg.CacheProvider;
              import com.fasterxml.jackson.databind.cfg.ConstructorDetector;
              import com.fasterxml.jackson.databind.cfg.ContextAttributes;
              import com.fasterxml.jackson.databind.cfg.HandlerInstantiator;
              import com.fasterxml.jackson.databind.deser.DeserializationProblemHandler;
              import com.fasterxml.jackson.databind.introspect.AccessorNamingStrategy;
              import com.fasterxml.jackson.databind.json.JsonMapper;
              import com.fasterxml.jackson.databind.jsontype.PolymorphicTypeValidator;
              import com.fasterxml.jackson.databind.jsontype.SubtypeResolver;
              import com.fasterxml.jackson.databind.jsontype.TypeResolverBuilder;
              import com.fasterxml.jackson.databind.node.JsonNodeFactory;
              import com.fasterxml.jackson.databind.ser.FilterProvider;
              import com.fasterxml.jackson.databind.ser.SerializerFactory;
              import com.fasterxml.jackson.databind.type.TypeFactory;

              import java.text.SimpleDateFormat;
              import java.util.Locale;
              import java.util.TimeZone;

              class A {
                  JsonMapper create(
                          Module module,
                          DeserializationProblemHandler handler,
                          PolymorphicTypeValidator validator,
                          TypeResolverBuilder<?> typeResolver,
                          FilterProvider filterProvider,
                          SerializerFactory serializerFactory,
                          PrettyPrinter prettyPrinter,
                          InjectableValues injectableValues,
                          ConstructorDetector constructorDetector,
                          CacheProvider cacheProvider,
                          AnnotationIntrospector introspector,
                          SubtypeResolver subtypeResolver,
                          HandlerInstantiator handlerInstantiator,
                          PropertyNamingStrategy namingStrategy,
                          AccessorNamingStrategy.Provider accessorNaming,
                          ContextAttributes attributes
                  ) {
                      return JsonMapper.builder()
                              .configure(MapperFeature.AUTO_DETECT_FIELDS, true)
                              .disable(SerializationFeature.INDENT_OUTPUT)
                              .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                              .addModule(module)
                              .addModules(module)
                              .findAndAddModules()
                              .addMixIn(Object.class, Comparable.class)
                              .registerSubtypes(Object.class)
                              .addHandler(handler)
                              .clearProblemHandlers()
                              .activateDefaultTyping(validator)
                              .activateDefaultTypingAsProperty(validator, ObjectMapper.DefaultTyping.NON_FINAL, "@type")
                              .deactivateDefaultTyping()
                              .setDefaultTyping(typeResolver)
                              .filterProvider(filterProvider)
                              .serializerFactory(serializerFactory)
                              .defaultPrettyPrinter(prettyPrinter)
                              .injectableValues(injectableValues)
                              .nodeFactory(JsonNodeFactory.instance)
                              .constructorDetector(constructorDetector)
                              .cacheProvider(cacheProvider)
                              .annotationIntrospector(introspector)
                              .typeFactory(TypeFactory.defaultInstance())
                              .subtypeResolver(subtypeResolver)
                              .changeDefaultVisibility(vc -> vc.withVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY))
                              .handlerInstantiator(handlerInstantiator)
                              .propertyNamingStrategy(namingStrategy)
                              .accessorNaming(accessorNaming)
                              .polymorphicTypeValidator(validator)
                              .defaultDateFormat(new SimpleDateFormat("yyyy-MM-dd"))
                              .defaultTimeZone(TimeZone.getDefault())
                              .defaultLocale(Locale.US)
                              .defaultBase64Variant(Base64Variants.MIME)
                              .defaultAttributes(attributes)
                              .changeDefaultPropertyInclusion(incl -> JsonInclude.Value.empty())
                              .defaultSetterInfo(JsonSetter.Value.empty())
                              .defaultMergeable(Boolean.TRUE)
                              .defaultLeniency(Boolean.TRUE)
                              .build();
                  }
              }
              """
          )
        );
    }

    @Test
    void singleDisable() {
        rewriteRun(
          java(
            """
              import com.fasterxml.jackson.databind.SerializationFeature;
              import com.fasterxml.jackson.databind.json.JsonMapper;

              class A {
                  JsonMapper create() {
                      JsonMapper mapper = new JsonMapper();
                      mapper.disable(SerializationFeature.INDENT_OUTPUT);
                      return mapper;
                  }
              }
              """,
            """
              import com.fasterxml.jackson.databind.SerializationFeature;
              import com.fasterxml.jackson.databind.json.JsonMapper;

              class A {
                  JsonMapper create() {
                      return JsonMapper.builder()
                              .disable(SerializationFeature.INDENT_OUTPUT)
                              .build();
                  }
              }
              """
          )
        );
    }

    @Test
    void unmappedSetterKeptWithTodo() {
        rewriteRun(
          // the builder declares no `setMixIns`, so the call the recipe keeps behind the TODO has no type
          spec -> spec.typeValidationOptions(TypeValidation.builder().methodInvocations(false).build()),
          java(
            """
              import com.fasterxml.jackson.annotation.JsonInclude;
              import com.fasterxml.jackson.databind.json.JsonMapper;

              import java.util.Map;

              class A {
                  JsonMapper create(Map<Class<?>, Class<?>> mixIns) {
                      JsonMapper mapper = new JsonMapper();
                      mapper.setMixIns(mixIns);
                      mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
                      return mapper;
                  }
              }
              """,
            """
              import com.fasterxml.jackson.annotation.JsonInclude;
              import com.fasterxml.jackson.databind.json.JsonMapper;

              import java.util.Map;

              class A {
                  JsonMapper create(Map<Class<?>, Class<?>> mixIns) {
                      return JsonMapper.builder()
                              // TODO setMixIns was removed from JsonMapper in Jackson 3.
                              .setMixIns(mixIns)
                              .changeDefaultPropertyInclusion(incl -> incl.withContentInclusion(JsonInclude.Include.NON_NULL).withValueInclusion(JsonInclude.Include.NON_NULL))
                              .build();
                  }
              }
              """,
            spec -> spec.afterRecipe(cu -> assertThat(untypedCalls(cu)).containsExactly("setMixIns"))
          )
        );
    }

    @Test
    void formatMapperRebuildKeepsBuilderCallsTyped() {
        rewriteRun(
          // Jackson 2 declares `rebuild()` on JsonMapper only, so YAMLMapper's has no type
          spec -> spec
            .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
              "jackson-annotations-2",
              "jackson-core-2",
              "jackson-databind-2",
              "jackson-dataformat-yaml-2"))
            .typeValidationOptions(TypeValidation.builder().methodInvocations(false).build()),
          java(
            """
              import com.fasterxml.jackson.annotation.JsonInclude;
              import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;

              class A {
                  YAMLMapper create() {
                      YAMLMapper mapper = new YAMLMapper();
                      System.out.println(mapper);
                      mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
                      return mapper;
                  }
              }
              """,
            """
              import com.fasterxml.jackson.annotation.JsonInclude;
              import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;

              class A {
                  YAMLMapper create() {
                      YAMLMapper mapper = new YAMLMapper();
                      System.out.println(mapper);
                      mapper = mapper.rebuild()
                              .changeDefaultPropertyInclusion(incl -> incl.withContentInclusion(JsonInclude.Include.NON_NULL).withValueInclusion(JsonInclude.Include.NON_NULL))
                              .build();
                      return mapper;
                  }
              }
              """,
            spec -> spec.afterRecipe(cu -> assertThat(untypedCalls(cu)).containsExactly("rebuild"))
          )
        );
    }

    private static List<String> untypedCalls(J.CompilationUnit cu) {
        return new JavaIsoVisitor<List<String>>() {
            @Override
            public J.MethodInvocation visitMethodInvocation(J.MethodInvocation method, List<String> untyped) {
                if (method.getMethodType() == null) {
                    untyped.add(method.getSimpleName());
                }
                return super.visitMethodInvocation(method, untyped);
            }
        }.reduce(cu, new ArrayList<>());
    }

    @Nested
    class BuilderMigration {

        @Test
        void multipleSetters() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          JsonMapper mapper = new JsonMapper();
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          mapper.enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          return JsonMapper.builder()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Test
        void registerModuleRenamedToAddModule() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.Module;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create(Module module) {
                          JsonMapper mapper = new JsonMapper();
                          mapper.registerModule(module);
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.Module;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create(Module module) {
                          return JsonMapper.builder()
                                  .addModule(module)
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Issue("https://github.com/moderneinc/customer-requests/issues/2750")
        @Test
        void transparentInitializerShapesStillFold() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.ObjectMapper;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      ObjectMapper viaCast() {
                          ObjectMapper mapper = (ObjectMapper) new JsonMapper();
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          return mapper;
                      }

                      JsonMapper viaChainedAssignment() {
                          JsonMapper a;
                          JsonMapper b = a = new JsonMapper();
                          b.enable(SerializationFeature.INDENT_OUTPUT);
                          return a;
                      }

                      void viaArrayAccess(JsonMapper[] mappers) {
                          JsonMapper mapper = mappers[0];
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          mappers[0] = mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.ObjectMapper;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      ObjectMapper viaCast() {
                          return (ObjectMapper) JsonMapper.builder()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                      }

                      JsonMapper viaChainedAssignment() {
                          JsonMapper a;
                          JsonMapper b = a = JsonMapper.builder()
                                  .enable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                          return a;
                      }

                      void viaArrayAccess(JsonMapper[] mappers) {
                          JsonMapper mapper = mappers[0].rebuild()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                          mappers[0] = mapper;
                      }
                  }
                  """
              )
            );
        }

        @Test
        void doNotFoldOverReferencesToChainedAssignmentAlias() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.ObjectMapper;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      void use(ObjectMapper m) {}

                      boolean readThroughAlias() {
                          JsonMapper a;
                          JsonMapper b = a = new JsonMapper();
                          boolean before = a.isEnabled(SerializationFeature.INDENT_OUTPUT);
                          b.enable(SerializationFeature.INDENT_OUTPUT);
                          return before;
                      }

                      void aliasEscapesToMethod() {
                          JsonMapper a;
                          JsonMapper b = a = new JsonMapper();
                          use(a);
                          b.enable(SerializationFeature.INDENT_OUTPUT);
                      }

                      JsonMapper settersThroughBothAliases() {
                          JsonMapper a;
                          JsonMapper b = a = new JsonMapper();
                          a.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                          b.enable(SerializationFeature.INDENT_OUTPUT);
                          return b;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.ObjectMapper;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      void use(ObjectMapper m) {}

                      boolean readThroughAlias() {
                          JsonMapper a;
                          JsonMapper b = a = new JsonMapper();
                          boolean before = a.isEnabled(SerializationFeature.INDENT_OUTPUT);
                          b = b.rebuild()
                                  .enable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                          return before;
                      }

                      void aliasEscapesToMethod() {
                          JsonMapper a;
                          JsonMapper b = a = new JsonMapper();
                          use(a);
                          b = b.rebuild()
                                  .enable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                      }

                      JsonMapper settersThroughBothAliases() {
                          JsonMapper a;
                          JsonMapper b = a = new JsonMapper();
                          a = a.rebuild()
                                  .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .build();
                          b = b.rebuild()
                                  .enable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                          return b;
                      }
                  }
                  """
              )
            );
        }

        @Test
        void fieldAssignedInLambdaRelocatesIntermediateStatement() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  import java.text.DateFormat;
                  import java.text.SimpleDateFormat;

                  class A {
                      JsonMapper mapper;
                      Runnable init = () -> {
                          mapper = new JsonMapper();
                          DateFormat df = new SimpleDateFormat("yyyy");
                          mapper.setDateFormat(df);
                      };
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  import java.text.DateFormat;
                  import java.text.SimpleDateFormat;

                  class A {
                      JsonMapper mapper;
                      Runnable init = () -> {
                          DateFormat df = new SimpleDateFormat("yyyy");
                          mapper = JsonMapper.builder()
                                  .defaultDateFormat(df)
                                  .build();
                      };
                  }
                  """
              )
            );
        }

        @Test
        void setDateFormatRenamedToDefaultDateFormat() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  import java.text.SimpleDateFormat;

                  class A {
                      JsonMapper create() {
                          JsonMapper mapper = new JsonMapper();
                          mapper.setDateFormat(new SimpleDateFormat("yyyy-MM-dd"));
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  import java.text.SimpleDateFormat;

                  class A {
                      JsonMapper create() {
                          return JsonMapper.builder()
                                  .defaultDateFormat(new SimpleDateFormat("yyyy-MM-dd"))
                                  .build();
                      }
                  }
                  """
              )
            );
        }
    }

    @Nested
    class CommentPreservation {

        @Test
        void commentsOnSettersPreserved() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          JsonMapper mapper = new JsonMapper();
                          // Disable indentation
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          // Fail on unknown
                          mapper.enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          return JsonMapper.builder()
                                  // Disable indentation
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  // Fail on unknown
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Test
        void blockCommentsOnSettersPreserved() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          JsonMapper mapper = new JsonMapper();
                          /* Disable indentation */
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          /* Fail on unknown */
                          mapper.enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          return JsonMapper.builder()
                                  /* Disable indentation */
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  /* Fail on unknown */
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Test
        void commentsPreservedOnFieldAssignment() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper mapper;

                      void configure() {
                          mapper = new JsonMapper();
                          // Disable indentation
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          // Fail on unknown
                          mapper.enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper mapper;

                      void configure() {
                          mapper = JsonMapper.builder()
                                  // Disable indentation
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  // Fail on unknown
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Test
        void fluentChainCommentsPreserved() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          return new JsonMapper()
                                  // Disable indentation
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  // Fail on unknown
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          return JsonMapper.builder()
                                  // Disable indentation
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  // Fail on unknown
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .build();
                      }
                  }
                  """
              )
            );
        }
    }

    @Nested
    class CommentFallback {

        @Test
        void mapperPassedToOtherMethod() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      void configure() {
                          JsonMapper mapper = new JsonMapper();
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          doSomething(mapper);
                      }
                      void doSomething(JsonMapper mapper) {}
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      void configure() {
                          JsonMapper mapper = JsonMapper.builder()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                          doSomething(mapper);
                      }
                      void doSomething(JsonMapper mapper) {}
                  }
                  """
              )
            );
        }

        @Test
        void mapperFromParameter() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      void configure(JsonMapper mapper) {
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      void configure(JsonMapper mapper) {
                          // TODO disable could not be folded to the builder of JsonMapper. Use mapper.rebuild().disable(...).build() or move to the mapper's instantiation site.
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                      }
                  }
                  """
              )
            );
        }

        @Test
        void objectMapperParameterOfCustomizer() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.ObjectMapper;

                  class Customizer {
                      void customize(ObjectMapper mapper) {
                          mapper.configure(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES, false);
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.ObjectMapper;

                  class Customizer {
                      void customize(ObjectMapper mapper) {
                          // TODO configure could not be folded to the builder of ObjectMapper. Use mapper.rebuild().configure(...).build() or move to the mapper's instantiation site.
                          mapper.configure(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES, false);
                      }
                  }
                  """
              )
            );
        }

        @Test
        void todoAfterTrailingCommentOfPreviousLine() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.ObjectMapper;
                  import com.fasterxml.jackson.databind.SerializationFeature;

                  class Customizer {
                      void customize(ObjectMapper mapper) {
                          mapper.configure(SerializationFeature.FAIL_ON_SELF_REFERENCES, true);//c1
                          mapper.configure(SerializationFeature.WRITE_SELF_REFERENCES_AS_NULL, true);//c2
                          // leading comment
                          mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.ObjectMapper;
                  import com.fasterxml.jackson.databind.SerializationFeature;

                  class Customizer {
                      void customize(ObjectMapper mapper) {
                          // TODO configure could not be folded to the builder of ObjectMapper. Use mapper.rebuild().configure(...).build() or move to the mapper's instantiation site.
                          mapper.configure(SerializationFeature.FAIL_ON_SELF_REFERENCES, true);//c1
                          // TODO configure could not be folded to the builder of ObjectMapper. Use mapper.rebuild().configure(...).build() or move to the mapper's instantiation site.
                          mapper.configure(SerializationFeature.WRITE_SELF_REFERENCES_AS_NULL, true);//c2
                          // leading comment
                          // TODO configure could not be folded to the builder of ObjectMapper. Use mapper.rebuild().configure(...).build() or move to the mapper's instantiation site.
                          mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
                      }
                  }
                  """
              )
            );
        }

        @Test
        void fieldAssignedInMethod() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper mapper;

                      void configure() {
                          mapper = new JsonMapper();
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          mapper.enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper mapper;

                      void configure() {
                          mapper = JsonMapper.builder()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .build();
                      }
                  }
                  """
              )
            );
        }


        @Test
        void setDateFormatWithAssignment() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  import java.text.SimpleDateFormat;

                  class A {
                      JsonMapper create() {
                          JsonMapper mapper = new JsonMapper();
                          SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
                          mapper.setDateFormat(dateFormat);
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  import java.text.SimpleDateFormat;

                  class A {
                      JsonMapper create() {
                          SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
                          return JsonMapper.builder()
                                  .defaultDateFormat(dateFormat)
                                  .build();
                      }
                  }
                  """
              )
            );
        }
    }

    @Nested
    class RewriteAsRebuild {

        @Test
        void trailingSetterAfterGapOnLocal() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          JsonMapper mapper = new JsonMapper();
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          System.out.println(mapper);
                          mapper.enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          JsonMapper mapper = JsonMapper.builder()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                          System.out.println(mapper);
                          mapper = mapper.rebuild()
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .build();
                          return mapper;
                      }
                  }
                  """
              )
            );
        }

        @Issue("https://github.com/moderneinc/customer-requests/issues/2750")
        @Test
        void settersNotHoistedOutOfControlFlowOrConsumingStatements() {
            rewriteRun(
              java(
                """
                  import java.util.Locale;
                  import com.fasterxml.jackson.databind.ObjectMapper;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper conditional(boolean production) {
                          JsonMapper mapper = new JsonMapper();
                          if (production) {
                              mapper.enable(SerializationFeature.INDENT_OUTPUT);
                          }
                          return mapper;
                      }

                      JsonMapper ternary(boolean flag, JsonMapper fallback) {
                          JsonMapper mapper = flag ? new JsonMapper() : fallback;
                          mapper.enable(SerializationFeature.INDENT_OUTPUT);
                          return mapper;
                      }

                      ObjectMapper consumed(Locale locale) {
                          JsonMapper mapper = new JsonMapper();
                          ObjectMapper configured = mapper.setLocale(locale);
                          return configured;
                      }
                  }
                  """,
                """
                  import java.util.Locale;
                  import com.fasterxml.jackson.databind.ObjectMapper;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper conditional(boolean production) {
                          JsonMapper mapper = new JsonMapper();
                          if (production) {
                              mapper = mapper.rebuild()
                                      .enable(SerializationFeature.INDENT_OUTPUT)
                                      .build();
                          }
                          return mapper;
                      }

                      JsonMapper ternary(boolean flag, JsonMapper fallback) {
                          JsonMapper mapper = flag ? new JsonMapper() : fallback;
                          mapper = mapper.rebuild()
                                  .enable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                          return mapper;
                      }

                      ObjectMapper consumed(Locale locale) {
                          JsonMapper mapper = new JsonMapper();
                          ObjectMapper configured = // TODO setLocale could not be folded to the builder of JsonMapper. Use mapper.rebuild().defaultLocale(...).build() or move to the mapper's instantiation site.
                                  mapper.setLocale(locale);
                          return configured;
                      }
                  }
                  """
              )
            );
        }

        @Test
        void trailingSettersCoalesceIntoOneRebuildChain() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          JsonMapper mapper = new JsonMapper();
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          System.out.println(mapper);
                          mapper.enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                          mapper.disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES);
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          JsonMapper mapper = JsonMapper.builder()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                          System.out.println(mapper);
                          mapper = mapper.rebuild()
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
                                  .build();
                          return mapper;
                      }
                  }
                  """
              )
            );
        }

        @Test
        void thisFieldSetterCoalescesIntoRebuild() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      private JsonMapper mapper = new JsonMapper();

                      void configure() {
                          this.mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          this.mapper.enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      private JsonMapper mapper = new JsonMapper();

                      void configure() {
                          this.mapper = this.mapper.rebuild()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Test
        void qualifiedFieldSetterRewritten() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      static class Holder {
                          JsonMapper mapper = new JsonMapper();
                      }

                      void configure(Holder holder) {
                          holder.mapper.disable(SerializationFeature.INDENT_OUTPUT);
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      static class Holder {
                          JsonMapper mapper = new JsonMapper();
                      }

                      void configure(Holder holder) {
                          holder.mapper = holder.mapper.rebuild()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Test
        void finalLocalIsUnfinalizedAndRewritten() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          final JsonMapper mapper = new JsonMapper();
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          System.out.println(mapper);
                          mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          JsonMapper mapper = JsonMapper.builder()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                          System.out.println(mapper);
                          mapper = mapper.rebuild()
                                  .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                                  .build();
                          return mapper;
                      }
                  }
                  """
              )
            );
        }

        @Test
        void finalLocalFromMethodCallCoalescesRebuildChain() {
            // Regression coverage for https://github.com/openrewrite/rewrite-jackson/issues/155
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      private static JsonMapper initObjectMapper() {
                          return new JsonMapper();
                      }

                      private static JsonMapper initObjectMapperWithIso8601Dates() {
                          final JsonMapper mapper = initObjectMapper();
                          mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
                          mapper.disable(SerializationFeature.WRITE_DATE_TIMESTAMPS_AS_NANOSECONDS);
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      private static JsonMapper initObjectMapper() {
                          return new JsonMapper();
                      }

                      private static JsonMapper initObjectMapperWithIso8601Dates() {
                          final JsonMapper mapper = initObjectMapper().rebuild()
                                  .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                                  .disable(SerializationFeature.WRITE_DATE_TIMESTAMPS_AS_NANOSECONDS)
                                  .build();
                          return mapper;
                      }
                  }
                  """
              )
            );
        }

        @Test
        void nonFinalLocalFromMethodCallFoldsIntoInitializer() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      private static JsonMapper initObjectMapper() {
                          return new JsonMapper();
                      }

                      private static JsonMapper build() {
                          JsonMapper mapper = initObjectMapper();
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      private static JsonMapper initObjectMapper() {
                          return new JsonMapper();
                      }

                      private static JsonMapper build() {
                          JsonMapper mapper = initObjectMapper().rebuild()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                          return mapper;
                      }
                  }
                  """
              )
            );
        }

        @Test
        void finalLocalCapturedByLambdaKeepsTodoComment() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  import java.util.function.Supplier;

                  class A {
                      Supplier<JsonMapper> create() {
                          final JsonMapper mapper = new JsonMapper();
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          return () -> mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  import java.util.function.Supplier;

                  class A {
                      Supplier<JsonMapper> create() {
                          final JsonMapper mapper = JsonMapper.builder()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                          return () -> mapper;
                      }
                  }
                  """
              )
            );
        }

        @Test
        void finalLocalCapturedByAnonymousClassKeepsTodoComment() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      Runnable create() {
                          final JsonMapper mapper = new JsonMapper();
                          System.out.println(mapper);
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          return new Runnable() {
                              @Override public void run() {
                                  System.out.println(mapper);
                              }
                          };
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      Runnable create() {
                          final JsonMapper mapper = new JsonMapper();
                          System.out.println(mapper);
                          // TODO disable could not be folded to the builder of JsonMapper. Use mapper.rebuild().disable(...).build() or move to the mapper's instantiation site.
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          return new Runnable() {
                              @Override public void run() {
                                  System.out.println(mapper);
                              }
                          };
                      }
                  }
                  """
              )
            );
        }

        @Test
        void finalFieldStillGetsTodoComment() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      private final JsonMapper mapper = new JsonMapper();

                      void configure() {
                          this.mapper.disable(SerializationFeature.INDENT_OUTPUT);
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      private final JsonMapper mapper = new JsonMapper();

                      void configure() {
                          // TODO disable could not be folded to the builder of JsonMapper. Use mapper.rebuild().disable(...).build() or move to the mapper's instantiation site.
                          this.mapper.disable(SerializationFeature.INDENT_OUTPUT);
                      }
                  }
                  """
              )
            );
        }
    }

    @Nested
    class FluentChain {

        @Test
        void fluentChainReturnStatement() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          return new JsonMapper()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          return JsonMapper.builder()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Test
        void fluentChainFieldInitializer() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper mapper = new JsonMapper()
                              .disable(SerializationFeature.INDENT_OUTPUT);
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper mapper = JsonMapper.builder()
                              .disable(SerializationFeature.INDENT_OUTPUT)
                              .build();
                  }
                  """
              )
            );
        }

        @Test
        void fluentChainWithSetTimeZone() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  import java.util.TimeZone;

                  class A {
                      JsonMapper create() {
                          return new JsonMapper()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .setTimeZone(TimeZone.getDefault());
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  import java.util.TimeZone;

                  class A {
                      JsonMapper create() {
                          return JsonMapper.builder()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .defaultTimeZone(TimeZone.getDefault())
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Test
        void fluentChainSetDefaultPropertyInclusionWithRawInclude() {
            rewriteRun(
              spec -> spec
                .recipes(new MigrateMapperSettersToBuilder(), new UpdateSerializationInclusionConfiguration()),
              java(
                """
                  import com.fasterxml.jackson.annotation.JsonInclude;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  import java.util.TimeZone;

                  class A {
                      JsonMapper create() {
                          return new JsonMapper()
                                  .setTimeZone(TimeZone.getDefault())
                                  .setDefaultPropertyInclusion(JsonInclude.Include.NON_NULL);
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.annotation.JsonInclude;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  import java.util.TimeZone;

                  class A {
                      JsonMapper create() {
                          return JsonMapper.builder()
                                  .defaultTimeZone(TimeZone.getDefault())
                                  .changeDefaultPropertyInclusion(incl -> incl.withContentInclusion(JsonInclude.Include.NON_NULL).withValueInclusion(JsonInclude.Include.NON_NULL))
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Test
        void fluentChainWithTrailingNonSetterMethod() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      String create() {
                          return new JsonMapper()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .writeValueAsString("test");
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      String create() {
                          return JsonMapper.builder()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .build()
                                  .writeValueAsString("test");
                      }
                  }
                  """
              )
            );
        }
    }

    @Nested
    class FormatAlignedMappers {


        @ParameterizedTest
        @ValueSource(strings = {"avro.AvroMapper", "cbor.databind.CBORMapper", "csv.CsvMapper", "ion.IonObjectMapper",
          "smile.databind.SmileMapper", "xml.XmlMapper", "yaml.YAMLMapper"})
        void formatMapperSettersMigratedToBuilder(String mapper) {
            String simpleName = mapper.substring(mapper.lastIndexOf('.') + 1);
            rewriteRun(
              spec -> spec.parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                "jackson-annotations-2",
                "jackson-core-2",
                "jackson-databind-2",
                "jackson-dataformat-" + mapper.substring(0, mapper.indexOf('.')) + "-2")),
              java(
                """
                  import com.fasterxml.jackson.databind.Module;
                  import com.fasterxml.jackson.dataformat.%1$s;

                  class A {
                      %2$s create(Module module) {
                          %2$s mapper = new %2$s();
                          mapper.registerModule(module);
                          return mapper;
                      }
                  }
                  """.formatted(mapper, simpleName),
                """
                  import com.fasterxml.jackson.databind.Module;
                  import com.fasterxml.jackson.dataformat.%1$s;

                  class A {
                      %2$s create(Module module) {
                          return %2$s.builder()
                                  .addModule(module)
                                  .build();
                      }
                  }
                  """.formatted(mapper, simpleName)
              )
            );
        }

        @Test
        void mapperConstructedWithFactoryBuiltFromThatFactory() {
            rewriteRun(
              spec -> spec
                .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                  "jackson-annotations-2",
                  "jackson-core-2",
                  "jackson-databind-2",
                  "jackson-dataformat-yaml-2")),
              java(
                """
                  import com.fasterxml.jackson.databind.Module;
                  import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
                  import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;

                  class A {
                      YAMLMapper create(YAMLFactory factory, Module module) {
                          YAMLMapper mapper = new YAMLMapper(factory);
                          mapper.registerModule(module);
                          return mapper;
                      }

                      YAMLMapper chain(YAMLFactory factory, Module module) {
                          return (YAMLMapper) new YAMLMapper(factory).registerModule(module);
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.Module;
                  import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
                  import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;

                  class A {
                      YAMLMapper create(YAMLFactory factory, Module module) {
                          return YAMLMapper.builder(factory)
                                  .addModule(module)
                                  .build();
                      }

                      YAMLMapper chain(YAMLFactory factory, Module module) {
                          return (YAMLMapper) YAMLMapper.builder(factory)
                                  .addModule(module)
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Test
        void yamlMapperFluentChain() {
            rewriteRun(
              spec -> spec.parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                "jackson-annotations-2",
                "jackson-core-2",
                "jackson-databind-2",
                "jackson-dataformat-yaml-2")),
              java(
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;

                  class A {
                      YAMLMapper create() {
                          return new YAMLMapper()
                                  .disable(SerializationFeature.INDENT_OUTPUT);
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;

                  class A {
                      YAMLMapper create() {
                          return YAMLMapper.builder()
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                      }
                  }
                  """
              )
            );
        }
    }

    @Nested
    class MixedFluentAndSetters {

        @Test
        void fluentChainAssignedToVariableFollowedBySetters() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.MapperFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          JsonMapper mapper = new JsonMapper()
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES);
                          mapper.enable(SerializationFeature.INDENT_OUTPUT);
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.MapperFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          return JsonMapper.builder()
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES)
                                  .enable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Issue("https://github.com/moderneinc/customer-requests/issues/2750")
        @Test
        void fluentChainAsConstructorArgumentKeepsOuterSetters() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.Module;
                  import com.fasterxml.jackson.databind.ObjectMapper;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class Service {
                      Service(ObjectMapper mapper) {}
                      void setRetries(int retries) {}
                  }

                  class A {
                      void test(Module module) {
                          Service service = new Service(new JsonMapper().registerModule(module));
                          service.setRetries(3);
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.Module;
                  import com.fasterxml.jackson.databind.ObjectMapper;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class Service {
                      Service(ObjectMapper mapper) {}
                      void setRetries(int retries) {}
                  }

                  class A {
                      void test(Module module) {
                          Service service = new Service(JsonMapper.builder()
                                  .addModule(module)
                                  .build());
                          service.setRetries(3);
                      }
                  }
                  """
              )
            );
        }

        @Test
        void fluentChainAssignedToVariableFollowedByMultipleSetters() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.Module;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create(Module module) {
                          JsonMapper mapper = new JsonMapper()
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          mapper.registerModule(module);
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.Module;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create(Module module) {
                          return JsonMapper.builder()
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .addModule(module)
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Test
        void fluentChainAssignedToFieldFollowedBySetters() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper mapper;

                      void configure() {
                          mapper = new JsonMapper()
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper mapper;

                      void configure() {
                          mapper = JsonMapper.builder()
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Test
        void fluentChainFollowedBySetterThenUsedElsewhere() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          JsonMapper mapper = new JsonMapper()
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          doSomething(mapper);
                          return mapper;
                      }
                      void doSomething(JsonMapper mapper) {}
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          JsonMapper mapper = JsonMapper.builder()
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .build();
                          doSomething(mapper);
                          return mapper;
                      }
                      void doSomething(JsonMapper mapper) {}
                  }
                  """
              )
            );
        }

        @Test
        void fluentChainFollowedBySetterThenUnknownMethod() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.annotation.JsonInclude;
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          JsonMapper mapper = new JsonMapper()
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                          mapper.disable(SerializationFeature.INDENT_OUTPUT);
                          mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.annotation.JsonInclude;
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.SerializationFeature;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          return JsonMapper.builder()
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .disable(SerializationFeature.INDENT_OUTPUT)
                                  .changeDefaultPropertyInclusion(incl -> incl.withContentInclusion(JsonInclude.Include.NON_NULL).withValueInclusion(JsonInclude.Include.NON_NULL))
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Test
        void serializationInclusionWithNestedIncludeImport() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.annotation.JsonInclude.Include;
                  import com.fasterxml.jackson.databind.ObjectMapper;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      ObjectMapper create() {
                          JsonMapper mapper = new JsonMapper();
                          mapper.setSerializationInclusion(Include.NON_NULL);
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.annotation.JsonInclude.Include;
                  import com.fasterxml.jackson.databind.ObjectMapper;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      ObjectMapper create() {
                          return JsonMapper.builder()
                                  .changeDefaultPropertyInclusion(incl -> incl.withContentInclusion(Include.NON_NULL).withValueInclusion(Include.NON_NULL))
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Test
        void registerModuleWithLocalModuleDeclaredBetween() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.JsonDeserializer;
                  import com.fasterxml.jackson.databind.json.JsonMapper;
                  import com.fasterxml.jackson.databind.module.SimpleModule;

                  class A {
                      JsonMapper create(JsonDeserializer<String> deserializer) {
                          JsonMapper mapper = new JsonMapper();
                          SimpleModule module = new SimpleModule();
                          module.addDeserializer(String.class, deserializer);
                          mapper.registerModule(module);
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.JsonDeserializer;
                  import com.fasterxml.jackson.databind.json.JsonMapper;
                  import com.fasterxml.jackson.databind.module.SimpleModule;

                  class A {
                      JsonMapper create(JsonDeserializer<String> deserializer) {
                          SimpleModule module = new SimpleModule();
                          module.addDeserializer(String.class, deserializer);
                          return JsonMapper.builder()
                                  .addModule(module)
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Test
        void registerModuleWithLocalModuleDeclaredBetweenFluentChain() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.JsonDeserializer;
                  import com.fasterxml.jackson.databind.json.JsonMapper;
                  import com.fasterxml.jackson.databind.module.SimpleModule;

                  class A {
                      JsonMapper create(JsonDeserializer<String> deserializer) {
                          JsonMapper mapper = new JsonMapper()
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                          SimpleModule module = new SimpleModule();
                          module.addDeserializer(String.class, deserializer);
                          mapper.registerModule(module);
                          return mapper;
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.DeserializationFeature;
                  import com.fasterxml.jackson.databind.JsonDeserializer;
                  import com.fasterxml.jackson.databind.json.JsonMapper;
                  import com.fasterxml.jackson.databind.module.SimpleModule;

                  class A {
                      JsonMapper create(JsonDeserializer<String> deserializer) {
                          SimpleModule module = new SimpleModule();
                          module.addDeserializer(String.class, deserializer);
                          return JsonMapper.builder()
                                  .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                  .addModule(module)
                                  .build();
                      }
                  }
                  """
              )
            );
        }

        @Test
        void registerModuleWithLocalModuleDeclaredBetweenAssignedToField() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.JsonDeserializer;
                  import com.fasterxml.jackson.databind.json.JsonMapper;
                  import com.fasterxml.jackson.databind.module.SimpleModule;

                  class A {
                      JsonMapper objectMapper;

                      void configure(JsonDeserializer<String> deserializer) {
                          objectMapper = new JsonMapper();
                          SimpleModule module = new SimpleModule();
                          module.addDeserializer(String.class, deserializer);
                          objectMapper.registerModule(module);
                      }
                  }
                  """,
                """
                  import com.fasterxml.jackson.databind.JsonDeserializer;
                  import com.fasterxml.jackson.databind.json.JsonMapper;
                  import com.fasterxml.jackson.databind.module.SimpleModule;

                  class A {
                      JsonMapper objectMapper;

                      void configure(JsonDeserializer<String> deserializer) {
                          SimpleModule module = new SimpleModule();
                          module.addDeserializer(String.class, deserializer);
                          objectMapper = JsonMapper.builder()
                                  .addModule(module)
                                  .build();
                      }
                  }
                  """
              )
            );
        }
    }

    @Nested
    class NonSetterMethodsNotFolded {

        @Issue("https://github.com/moderneinc/customer-requests/issues/2225")
        @Test
        void readValueNotFoldedIntoBuilder() {
            rewriteRun(
              java(
                """
                  import java.io.InputStream;
                  import java.util.List;
                  import com.fasterxml.jackson.databind.PropertyNamingStrategies;
                  import com.fasterxml.jackson.databind.json.JsonMapper;
                  import com.fasterxml.jackson.databind.Module;

                  class A {
                      List<Object> read(InputStream inputStream, Module module) throws Exception {
                          JsonMapper mapper = new JsonMapper();
                          mapper.registerModule(module);
                          mapper.setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
                          List<Object> l = mapper.readValue(inputStream, List.class);
                          return l;
                      }
                  }
                  """,
                """
                  import java.io.InputStream;
                  import java.util.List;
                  import com.fasterxml.jackson.databind.PropertyNamingStrategies;
                  import com.fasterxml.jackson.databind.json.JsonMapper;
                  import com.fasterxml.jackson.databind.Module;

                  class A {
                      List<Object> read(InputStream inputStream, Module module) throws Exception {
                          JsonMapper mapper = JsonMapper.builder()
                                  .addModule(module)
                                  .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                                  .build();
                          return mapper.readValue(inputStream, List.class);
                      }
                  }
                  """
              )
            );
        }

        @Test
        void voidWriteValueNotFoldedIntoBuilder() {
            rewriteRun(
              java(
                """
                  import java.io.StringWriter;
                  import java.text.SimpleDateFormat;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      void write(StringWriter writer, Object value) throws Exception {
                          JsonMapper mapper = new JsonMapper();
                          mapper.setDateFormat(new SimpleDateFormat("yyyy"));
                          mapper.writeValue(writer, value);
                      }
                  }
                  """,
                """
                  import java.io.StringWriter;
                  import java.text.SimpleDateFormat;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      void write(StringWriter writer, Object value) throws Exception {
                          JsonMapper mapper = JsonMapper.builder()
                                  .defaultDateFormat(new SimpleDateFormat("yyyy"))
                                  .build();
                          mapper.writeValue(writer, value);
                      }
                  }
                  """
              )
            );
        }

        @Issue("https://github.com/openrewrite/rewrite-jackson/issues/130")
        @Test
        void writeValueAsStringNotFoldedIntoBuilder() {
            rewriteRun(
              java(
                """
                  import java.util.Map;
                  import com.fasterxml.jackson.core.JsonProcessingException;
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      String convert(Map<String, Object> customPropertyMap) {
                          JsonMapper mapper = new JsonMapper();
                          String customProperties;
                          try {
                              customProperties = mapper.writeValueAsString(customPropertyMap);
                          } catch (JsonProcessingException ex) {
                              throw new RuntimeException(ex);
                          }
                          return customProperties;
                      }
                  }
                  """
              )
            );
        }
    }

    @Nested
    class NoChange {

        @Test
        void noSetterCalls() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      JsonMapper create() {
                          JsonMapper mapper = new JsonMapper();
                          return mapper;
                      }
                  }
                  """
              )
            );
        }

        @Test
        void nonMapperMethodInvocation() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class A {
                      String test(JsonMapper mapper) {
                          String s = "hello";
                          s.toUpperCase();
                          return s;
                      }
                  }
                  """
              )
            );
        }

        @Issue("https://github.com/moderneinc/customer-requests/issues/2750")
        @Test
        void settersOnObjectConstructedWithMapperArgument() {
            rewriteRun(
              java(
                """
                  import com.fasterxml.jackson.databind.json.JsonMapper;

                  class JobCredentialListService {
                      JobCredentialListService(JsonMapper mapper) {}
                      void setApplicationEventPublisher(Object o) {}
                      void setEntityManager(Object o) {}
                      void setDateFormat(Object df) {}
                  }

                  class MyTest {
                      JobCredentialListService service;

                      void declaredLocal(Object applicationEventPublisherSpy, Object entityManagerMock) {
                          JobCredentialListService service = new JobCredentialListService(new JsonMapper());
                          service.setApplicationEventPublisher(applicationEventPublisherSpy);
                          service.setEntityManager(entityManagerMock);
                      }

                      void assignedField(Object df) {
                          service = new JobCredentialListService(new JsonMapper());
                          service.setDateFormat(df);
                      }
                  }
                  """
              )
            );
        }
    }

    @Test
    void enableDefaultTypingAndVisibility() {
        rewriteRun(
          java(
            """
              import com.fasterxml.jackson.annotation.JsonAutoDetect;
              import com.fasterxml.jackson.annotation.JsonTypeInfo;
              import com.fasterxml.jackson.annotation.PropertyAccessor;
              import com.fasterxml.jackson.databind.ObjectMapper;
              import com.fasterxml.jackson.databind.json.JsonMapper;

              class Test {
                  JsonMapper redis() {
                      JsonMapper mapper = new JsonMapper();
                      mapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
                      mapper.enableDefaultTyping(ObjectMapper.DefaultTyping.NON_FINAL);
                      return mapper;
                  }

                  JsonMapper asWrapper() {
                      JsonMapper mapper = new JsonMapper();
                      mapper.enableDefaultTyping(ObjectMapper.DefaultTyping.NON_FINAL, JsonTypeInfo.As.PROPERTY);
                      return mapper;
                  }

                  JsonMapper asProperty() {
                      JsonMapper mapper = new JsonMapper();
                      mapper.enableDefaultTypingAsProperty(ObjectMapper.DefaultTyping.OBJECT_AND_NON_CONCRETE, "@class");
                      return mapper;
                  }

                  JsonMapper defaults() {
                      JsonMapper mapper = new JsonMapper();
                      mapper.enableDefaultTyping();
                      mapper.disableDefaultTyping();
                      return mapper;
                  }
              }
              """,
            """
              import com.fasterxml.jackson.annotation.JsonAutoDetect;
              import com.fasterxml.jackson.annotation.JsonTypeInfo;
              import com.fasterxml.jackson.annotation.PropertyAccessor;
              import com.fasterxml.jackson.databind.ObjectMapper;
              import com.fasterxml.jackson.databind.json.JsonMapper;
              import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;

              class Test {
                  JsonMapper redis() {
                      return JsonMapper.builder()
                              .changeDefaultVisibility(vc -> vc.withVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY))
                              .activateDefaultTyping(BasicPolymorphicTypeValidator.builder().allowIfSubType(Object.class).build(), ObjectMapper.DefaultTyping.NON_FINAL)
                              .build();
                  }

                  JsonMapper asWrapper() {
                      return JsonMapper.builder()
                              .activateDefaultTyping(BasicPolymorphicTypeValidator.builder().allowIfSubType(Object.class).build(), ObjectMapper.DefaultTyping.NON_FINAL, JsonTypeInfo.As.PROPERTY)
                              .build();
                  }

                  JsonMapper asProperty() {
                      return JsonMapper.builder()
                              .activateDefaultTypingAsProperty(BasicPolymorphicTypeValidator.builder().allowIfSubType(Object.class).build(), ObjectMapper.DefaultTyping.OBJECT_AND_NON_CONCRETE, "@class")
                              .build();
                  }

                  JsonMapper defaults() {
                      return JsonMapper.builder()
                              .activateDefaultTyping(BasicPolymorphicTypeValidator.builder().allowIfSubType(Object.class).build())
                              .deactivateDefaultTyping()
                              .build();
                  }
              }
              """
          )
        );
    }
}
