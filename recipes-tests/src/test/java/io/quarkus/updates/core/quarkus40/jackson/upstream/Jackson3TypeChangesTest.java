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

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.Issue;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;

class Jackson3TypeChangesTest implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.quarkus.updates.core.quarkus40.jackson.upstream.UpgradeJackson_2_3")
          .parser(JavaParser.fromJavaVersion().classpathFromResources(
            new InMemoryExecutionContext(),
            "jackson-annotations-2",
            "jackson-core-2",
            "jackson-databind-2",
            "jackson-dataformat-xml-2"));
    }

    @DocumentExample
    @Test
    void jsonFactory() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonFactory;

              class Test {
                  JsonFactory factory = new JsonFactory();
              }
              """,
            """
              import tools.jackson.core.json.JsonFactory;

              class Test {
                  JsonFactory factory = JsonFactory.builder()
                          .build();
              }
              """
          )
        );
    }


    @Test
    void jsonDeserializer() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.JsonDeserializer;

              class CustomDeserializer extends JsonDeserializer<String> {
                  @Override
                  public String deserialize(com.fasterxml.jackson.core.JsonParser p,
                                           com.fasterxml.jackson.databind.DeserializationContext ctxt) {
                      return null;
                  }
              }
              """,
            """
              import tools.jackson.databind.ValueDeserializer;

              class CustomDeserializer extends ValueDeserializer<String> {
                  @Override
                  public String deserialize(tools.jackson.core.JsonParser p,
                                           tools.jackson.databind.DeserializationContext ctxt) {
                      return null;
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonSerializer() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.JsonSerializer;

              class CustomSerializer extends JsonSerializer<String> {
                  @Override
                  public void serialize(String value,
                                       com.fasterxml.jackson.core.JsonGenerator gen,
                                       com.fasterxml.jackson.databind.SerializerProvider provider) {
                  }
              }
              """,
            """
              import tools.jackson.databind.SerializationContext;
              import tools.jackson.databind.ValueSerializer;

              class CustomSerializer extends ValueSerializer<String> {
                  @Override
                  public void serialize(String value,
                                       tools.jackson.core.JsonGenerator gen,
                                       SerializationContext provider) {
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonSerializable() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.JsonSerializable;

              class CustomObject implements JsonSerializable {
                  @Override
                  public void serialize(com.fasterxml.jackson.core.JsonGenerator gen,
                                       com.fasterxml.jackson.databind.SerializerProvider serializers) {
                  }
              }
              """,
            """
              import tools.jackson.databind.JacksonSerializable;
              import tools.jackson.databind.SerializationContext;

              class CustomObject implements JacksonSerializable {
                  @Override
                  public void serialize(tools.jackson.core.JsonGenerator gen,
                                       SerializationContext serializers) {
                  }
              }
              """
          )
        );
    }

    @Test
    void serializerProvider() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.SerializerProvider;

              class Test {
                  void test(SerializerProvider provider) {
                      provider.getConfig();
                  }
              }
              """,
            """
              import tools.jackson.databind.SerializationContext;

              class Test {
                  void test(SerializationContext provider) {
                      provider.getConfig();
                  }
              }
              """
          )
        );
    }

    @Test
    void textNode() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.node.TextNode;

              class Test {
                  TextNode node = TextNode.valueOf("test");
              }
              """,
            """
              import tools.jackson.databind.node.StringNode;

              class Test {
                  StringNode node = StringNode.valueOf("test");
              }
              """
          )
        );
    }

    @Test
    void module() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.Module;

              class CustomModule extends Module {
                  @Override
                  public String getModuleName() {
                      return "custom";
                  }
              }
              """,
            """
              import tools.jackson.databind.JacksonModule;

              class CustomModule extends JacksonModule {
                  @Override
                  public String getModuleName() {
                      return "custom";
                  }
              }
              """
          )
        );
    }

    @Test
    void xml() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.dataformat.xml.deser.FromXmlParser;
              import com.fasterxml.jackson.dataformat.xml.ser.ToXmlGenerator;

              class XmlThings {
                  public final FromXmlParser.Feature readFeature = FromXmlParser.Feature.EMPTY_ELEMENT_AS_NULL;
                  public final ToXmlGenerator.Feature writeFeature = ToXmlGenerator.Feature.WRITE_XML_DECLARATION;
              }
              """,
            """
              import tools.jackson.dataformat.xml.XmlReadFeature;
              import tools.jackson.dataformat.xml.XmlWriteFeature;

              class XmlThings {
                  public final XmlReadFeature readFeature = XmlReadFeature.EMPTY_ELEMENT_AS_NULL;
                  public final XmlWriteFeature writeFeature = XmlWriteFeature.WRITE_XML_DECLARATION;
              }
              """
          )
        );
    }

    @Test
    void cborAndSmileMappersLeaveTheirDatabindPackages() {
        rewriteRun(
          spec -> spec
            .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
              "jackson-core-2",
              "jackson-databind-2",
              "jackson-dataformat-cbor-2",
              "jackson-dataformat-smile-2")),
          //language=java
          java(
            """
              import com.fasterxml.jackson.dataformat.cbor.databind.CBORMapper;
              import com.fasterxml.jackson.dataformat.smile.databind.SmileMapper;

              class Mappers {
                  CBORMapper cbor = new CBORMapper();
                  SmileMapper smile = new SmileMapper();
              }
              """,
            """
              import tools.jackson.dataformat.cbor.CBORMapper;
              import tools.jackson.dataformat.smile.SmileMapper;

              class Mappers {
                  CBORMapper cbor = new CBORMapper();
                  SmileMapper smile = new SmileMapper();
              }
              """
          )
        );
    }

    @Test
    void simpleFilterProvider() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.ser.impl.SimpleFilterProvider;

              class Test {
                  SimpleFilterProvider provider = new SimpleFilterProvider();
              }
              """,
            """
              import tools.jackson.databind.ser.std.SimpleFilterProvider;

              class Test {
                  SimpleFilterProvider provider = new SimpleFilterProvider();
              }
              """
          )
        );
    }

    @Test
    void simpleBeanPropertyFilter() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.ser.impl.SimpleBeanPropertyFilter;

              class Test {
                  SimpleBeanPropertyFilter filter = SimpleBeanPropertyFilter.serializeAll();
              }
              """,
            """
              import tools.jackson.databind.ser.std.SimpleBeanPropertyFilter;

              class Test {
                  SimpleBeanPropertyFilter filter = SimpleBeanPropertyFilter.serializeAll();
              }
              """
          )
        );
    }

    @Issue("https://github.com/openrewrite/rewrite-jackson/issues/75")
    @Test
    void jsonParseException() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonGenerationException;
              import com.fasterxml.jackson.core.JsonParseException;

              class Test {
                  void handle(JsonParseException e) {
                      e.printStackTrace();
                  }
                  void handle(JsonGenerationException e) {
                      e.printStackTrace();
                  }
              }
              """,
            """
              import tools.jackson.core.exc.StreamReadException;
              import tools.jackson.core.exc.StreamWriteException;

              class Test {
                  void handle(StreamReadException e) {
                      e.printStackTrace();
                  }
                  void handle(StreamWriteException e) {
                      e.printStackTrace();
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonFactoryWithFeatureFlags() {
        // End-to-end: legacy JsonParser.Feature/JsonGenerator.Feature constants, plus a mix of
        // constants whose names changed across Jackson 2 modern → Jackson 3, should all land at
        // their correct Jackson 3 destinations after the full pipeline.
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonFactory;
              import com.fasterxml.jackson.core.JsonGenerator;
              import com.fasterxml.jackson.core.JsonParser;

              class Test {
                  JsonFactory factory = new JsonFactory()
                          .enable(JsonParser.Feature.ALLOW_COMMENTS)
                          .disable(JsonGenerator.Feature.QUOTE_FIELD_NAMES);
              }
              """,
            """
              import tools.jackson.core.json.JsonReadFeature;
              import tools.jackson.core.json.JsonWriteFeature;
              import tools.jackson.core.json.JsonFactory;

              class Test {
                  JsonFactory factory = JsonFactory.builder()
                          .enable(JsonReadFeature.ALLOW_JAVA_COMMENTS)
                          .disable(JsonWriteFeature.QUOTE_PROPERTY_NAMES)
                          .build();
              }
              """
          )
        );
    }

    @Test
    void defaultTypingMovedOutOfObjectMapper() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.ObjectMapper;
              import com.fasterxml.jackson.databind.json.JsonMapper;
              import com.fasterxml.jackson.databind.jsontype.PolymorphicTypeValidator;

              class Test {
                  ObjectMapper.DefaultTyping typing = ObjectMapper.DefaultTyping.NON_FINAL;

                  ObjectMapper configure(PolymorphicTypeValidator ptv) {
                      return JsonMapper.builder()
                        .activateDefaultTyping(ptv, ObjectMapper.DefaultTyping.EVERYTHING)
                        .build();
                  }
              }
              """,
            """
              import tools.jackson.databind.ObjectMapper;
              import tools.jackson.databind.json.JsonMapper;
              import tools.jackson.databind.jsontype.PolymorphicTypeValidator;
              import tools.jackson.databind.DefaultTyping;

              class Test {
                  DefaultTyping typing = DefaultTyping.NON_FINAL;

                  ObjectMapper configure(PolymorphicTypeValidator ptv) {
                      return JsonMapper.builder()
                        .activateDefaultTyping(ptv, DefaultTyping.EVERYTHING)
                        .build();
                  }
              }
              """
          )
        );
    }

    @Test
    void missingInjectableValueExceptionTypoFixed() {
        rewriteRun(
          spec -> spec.parser(JavaParser.fromJavaVersion()
            .classpathFromResources(new InMemoryExecutionContext(), "jackson-core-2", "jackson-databind-2")
            //language=java
            .dependsOn(
              """
                package com.fasterxml.jackson.databind.exc;

                public class MissingInjectableValueExcepion extends RuntimeException {
                }
                """
            )),
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.exc.MissingInjectableValueExcepion;

              class Test {
                  boolean handle(Runnable r) {
                      try {
                          r.run();
                          return true;
                      } catch (MissingInjectableValueExcepion e) {
                          return false;
                      }
                  }
              }
              """,
            """
              import tools.jackson.databind.exc.MissingInjectableValueException;

              class Test {
                  boolean handle(Runnable r) {
                      try {
                          r.run();
                          return true;
                      } catch (MissingInjectableValueException e) {
                          return false;
                      }
                  }
              }
              """
          )
        );
    }

    @Test
    void missingInjectableValueExceptionTypoFixedInCodeAlreadyOnJackson3() {
        rewriteRun(
          spec -> spec.parser(JavaParser.fromJavaVersion()
            .classpathFromResources(new InMemoryExecutionContext(), "jackson-core-3", "jackson-databind-3")),
          //language=java
          java(
            """
              import tools.jackson.databind.exc.MissingInjectableValueExcepion;

              class Test {
                  boolean isMissing(Exception e) {
                      return e instanceof MissingInjectableValueExcepion;
                  }
              }
              """,
            """
              import tools.jackson.databind.exc.MissingInjectableValueException;

              class Test {
                  boolean isMissing(Exception e) {
                      return e instanceof MissingInjectableValueException;
                  }
              }
              """
          )
        );
    }
}
