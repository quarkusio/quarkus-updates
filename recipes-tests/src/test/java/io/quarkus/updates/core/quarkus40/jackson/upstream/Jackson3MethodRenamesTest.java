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
import org.openrewrite.Issue;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;

class Jackson3MethodRenamesTest implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.quarkus.updates.core.quarkus40.jackson.upstream.UpgradeJackson_2_3")
          .parser(JavaParser.fromJavaVersion().classpath(
            "jackson-annotations", "jackson-core", "jackson-databind"));
    }

    @DocumentExample
    @Test
    void jsonGeneratorWriteObject() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonGenerator;

              class Test {
                  void test(JsonGenerator gen, Object value) throws Exception {
                      gen.writeObject(value);
                  }
              }
              """,
            """
              import tools.jackson.core.JsonGenerator;

              class Test {
                  void test(JsonGenerator gen, Object value) throws Exception {
                      gen.writePOJO(value);
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonGeneratorGetCodec() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonGenerator;

              class Test {
                  Object test(JsonGenerator gen) {
                      return gen.getCodec();
                  }
              }
              """,
            """
              import tools.jackson.core.JsonGenerator;

              class Test {
                  Object test(JsonGenerator gen) {
                      return gen.objectWriteContext();
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonGeneratorGetCurrentValue() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonGenerator;

              class Test {
                  Object test(JsonGenerator gen) {
                      return gen.getCurrentValue();
                  }
              }
              """,
            """
              import tools.jackson.core.JsonGenerator;

              class Test {
                  Object test(JsonGenerator gen) {
                      return gen.currentValue();
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonGeneratorLegacyAccessorMethods() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonGenerator;
              import com.fasterxml.jackson.core.JsonStreamContext;

              class Test {
                  JsonStreamContext context(JsonGenerator gen) {
                      return gen.getOutputContext();
                  }

                  Object target(JsonGenerator gen) {
                      return gen.getOutputTarget();
                  }

                  int buffered(JsonGenerator gen) {
                      return gen.getOutputBuffered();
                  }

                  boolean canOmit(JsonGenerator gen) {
                      return gen.canOmitFields();
                  }
              }
              """,
            """
              import tools.jackson.core.JsonGenerator;
              import tools.jackson.core.TokenStreamContext;

              class Test {
                  TokenStreamContext context(JsonGenerator gen) {
                      return gen.streamWriteContext();
                  }

                  Object target(JsonGenerator gen) {
                      return gen.streamWriteOutputTarget();
                  }

                  int buffered(JsonGenerator gen) {
                      return gen.streamWriteOutputBuffered();
                  }

                  boolean canOmit(JsonGenerator gen) {
                      return gen.canOmitProperties();
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonGeneratorSetCurrentValue() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonGenerator;

              class Test {
                  void test(JsonGenerator gen, Object value) {
                      gen.setCurrentValue(value);
                  }
              }
              """,
            """
              import tools.jackson.core.JsonGenerator;

              class Test {
                  void test(JsonGenerator gen, Object value) {
                      gen.assignCurrentValue(value);
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonGeneratorFieldMethods() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonGenerator;

              class Test {
                  void test(JsonGenerator gen) {
                      gen.writeArrayFieldStart("ananas");
                      gen.writeBinaryField("banana", new byte[]{1,2,3});
                      gen.writeBooleanField("carrot", true);
                      gen.writeFieldId(1L);
                      gen.writeFieldName("test");
                      gen.writeNullField("kiwi");
                      gen.writeNumberField("orange", 1.0);
                      gen.writeObjectField("peach", "peach");
                      gen.writeObjectFieldStart("pear");
                      gen.writeOmittedField("plum");
                      gen.writePOJOField("strawberry", "strawberry");
                      gen.writeStringField("watermelon", "watermelon");
                  }
              }
              """,
            """
              import tools.jackson.core.JsonGenerator;

              class Test {
                  void test(JsonGenerator gen) {
                      gen.writeArrayPropertyStart("ananas");
                      gen.writeBinaryProperty("banana", new byte[]{1,2,3});
                      gen.writeBooleanProperty("carrot", true);
                      gen.writePropertyId(1L);
                      gen.writeName("test");
                      gen.writeNullProperty("kiwi");
                      gen.writeNumberProperty("orange", 1.0);
                      gen.writePOJOProperty("peach", "peach");
                      gen.writeObjectPropertyStart("pear");
                      gen.writeOmittedProperty("plum");
                      gen.writePOJOProperty("strawberry", "strawberry");
                      gen.writeStringProperty("watermelon", "watermelon");
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonParserGetCodec() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonParser;

              class Test {
                  char[] test(JsonParser parser) {
                      return parser.getCodec();
                  }
              }
              """,
            """
              import tools.jackson.core.JsonParser;

              class Test {
                  char[] test(JsonParser parser) {
                      return parser.objectReadContext();
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonParserGetCurrentLocation() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonParser;
              import com.fasterxml.jackson.core.JsonLocation;

              class Test {
                  JsonLocation test(JsonParser parser) {
                      return parser.getCurrentLocation();
                  }
              }
              """,
            """
              import tools.jackson.core.JsonParser;
              import tools.jackson.core.TokenStreamLocation;

              class Test {
                  TokenStreamLocation test(JsonParser parser) {
                      return parser.currentLocation();
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonParserGetTokenLocation() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonParser;
              import com.fasterxml.jackson.core.JsonLocation;

              class Test {
                  JsonLocation test(JsonParser parser) {
                      return parser.getTokenLocation();
                  }
              }
              """,
            """
              import tools.jackson.core.JsonParser;
              import tools.jackson.core.TokenStreamLocation;

              class Test {
                  TokenStreamLocation test(JsonParser parser) {
                      return parser.currentTokenLocation();
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonParserGetCurrentValue() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonParser;

              class Test {
                  Object test(JsonParser parser) {
                      return parser.getCurrentValue();
                  }
              }
              """,
            """
              import tools.jackson.core.JsonParser;

              class Test {
                  Object test(JsonParser parser) {
                      return parser.currentValue();
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonParserSetCurrentValue() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonParser;

              class Test {
                  void test(JsonParser parser, Object value) {
                      parser.setCurrentValue(value);
                  }
              }
              """,
            """
              import tools.jackson.core.JsonParser;

              class Test {
                  void test(JsonParser parser, Object value) {
                      parser.assignCurrentValue(value);
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonParserGetCurrentToken() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonParser;
              import com.fasterxml.jackson.core.JsonToken;

              class Test {
                  JsonToken test(JsonParser parser) throws Exception {
                      return parser.getCurrentToken();
                  }
              }
              """,
            """
              import tools.jackson.core.JsonParser;
              import tools.jackson.core.JsonToken;

              class Test {
                  JsonToken test(JsonParser parser) throws Exception {
                      return parser.currentToken();
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonParserLegacyAccessorMethods() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonParser;
              import com.fasterxml.jackson.core.JsonStreamContext;
              import com.fasterxml.jackson.core.SerializableString;

              class Test {
                  JsonStreamContext context(JsonParser parser) {
                      return parser.getParsingContext();
                  }

                  Object inputSource(JsonParser parser) {
                      return parser.getInputSource();
                  }

                  String nextFieldName(JsonParser parser) throws Exception {
                      return parser.nextFieldName();
                  }

                  boolean nextFieldName(JsonParser parser, SerializableString name) throws Exception {
                      return parser.nextFieldName(name);
                  }
              }
              """,
            """
              import tools.jackson.core.JsonParser;
              import tools.jackson.core.SerializableString;
              import tools.jackson.core.TokenStreamContext;

              class Test {
                  TokenStreamContext context(JsonParser parser) {
                      return parser.streamReadContext();
                  }

                  Object inputSource(JsonParser parser) {
                      return parser.streamReadInputSource();
                  }

                  String nextFieldName(JsonParser parser) throws Exception {
                      return parser.nextName();
                  }

                  boolean nextFieldName(JsonParser parser, SerializableString name) throws Exception {
                      return parser.nextName(name);
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonParserGetCurrentName() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonParser;

              class Test {
                  String test(JsonParser parser) throws Exception {
                      return parser.getCurrentName();
                  }
              }
              """,
            """
              import tools.jackson.core.JsonParser;

              class Test {
                  String test(JsonParser parser) throws Exception {
                      return parser.currentName();
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonParserTextMethods() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonParser;

              class Test {
                  void test(JsonParser parser) {
                      String text = parser.getText();
                      char[] characters = parser.getTextCharacters();
                      int length = parser.getTextLength();
                      int offset = parser.getTextOffset();
                      boolean hasText = parser.hasTextCharacters();
                      String nextText = parser.nextTextValue();
                  }
              }
              """,
            """
              import tools.jackson.core.JsonParser;

              class Test {
                  void test(JsonParser parser) {
                      String text = parser.getString();
                      char[] characters = parser.getStringCharacters();
                      int length = parser.getStringLength();
                      int offset = parser.getStringOffset();
                      boolean hasText = parser.hasStringCharacters();
                      String nextText = parser.nextStringValue();
                  }
              }
              """
          )
        );
    }

    @Test
    void objectMapperGetSerializationConfig() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.ObjectMapper;
              import com.fasterxml.jackson.databind.SerializationConfig;

              class Test {
                  SerializationConfig test(ObjectMapper mapper) {
                      return mapper.getSerializationConfig();
                  }
              }
              """,
            """
              import tools.jackson.databind.ObjectMapper;
              import tools.jackson.databind.SerializationConfig;

              class Test {
                  SerializationConfig test(ObjectMapper mapper) {
                      return /* TODO serializationConfig() is not to be used by application code in Jackson 3 (see https://github.com/FasterXML/jackson-databind/blob/3.x/src/main/java/tools/jackson/databind/ObjectMapper.java#L417). Consider using builder configuration instead. */ mapper.serializationConfig();
                  }
              }
              """
          )
        );
    }

    @Test
    void objectMapperGetDeserializationConfig() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.ObjectMapper;
              import com.fasterxml.jackson.databind.DeserializationConfig;

              class Test {
                  DeserializationConfig test(ObjectMapper mapper) {
                      return mapper.getDeserializationConfig();
                  }
              }
              """,
            """
              import tools.jackson.databind.ObjectMapper;
              import tools.jackson.databind.DeserializationConfig;

              class Test {
                  DeserializationConfig test(ObjectMapper mapper) {
                      return /* TODO deserializationConfig() is not to be used by application code in Jackson 3 (see https://github.com/FasterXML/jackson-databind/blob/3.x/src/main/java/tools/jackson/databind/ObjectMapper.java#L427). Consider using builder configuration instead. */ mapper.deserializationConfig();
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonMapperGetSerializationConfig() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.SerializationConfig;
              import com.fasterxml.jackson.databind.json.JsonMapper;

              class Test {
                  SerializationConfig test(JsonMapper mapper) {
                      return mapper.getSerializationConfig();
                  }
              }
              """,
            """
              import tools.jackson.databind.SerializationConfig;
              import tools.jackson.databind.json.JsonMapper;

              class Test {
                  SerializationConfig test(JsonMapper mapper) {
                      return /* TODO serializationConfig() is not to be used by application code in Jackson 3 (see https://github.com/FasterXML/jackson-databind/blob/3.x/src/main/java/tools/jackson/databind/ObjectMapper.java#L417). Consider using builder configuration instead. */ mapper.serializationConfig();
                  }
              }
              """
          )
        );
    }

    @Test
    void jsonNodeMethods() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.JsonNode;
              import java.util.Iterator;
              import java.util.List;
              import java.util.Map;

              class Test {
                  void test(JsonNode node) {
                      String text = node.asText();
                      Iterator<JsonNode> elements = node.elements();
                      Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
                      Iterator<String> names = node.fieldNames();
                      List<String> textValues = node.findValuesAsText("mango");
                      boolean isContainer = node.isContainerNode();
                      boolean isString = node.isTextual();
                      String textValue = node.textValue();
                      var modifiedNode = node.with("pineapple");
                  }
              }
              """,
            """
              import tools.jackson.databind.JsonNode;
              import java.util.Iterator;
              import java.util.List;
              import java.util.Map;

              class Test {
                  void test(JsonNode node) {
                      String text = node.asString();
                      Iterator<JsonNode> elements = node.values().iterator();
                      Iterator<Map.Entry<String, JsonNode>> fields = node.properties().iterator();
                      Iterator<String> names = node.propertyNames().iterator();
                      List<String> textValues = node.findValuesAsString("mango");
                      boolean isContainer = node.isContainer();
                      boolean isString = node.isString();
                      String textValue = node.stringValue(null);
                      var modifiedNode = node.withObject("pineapple");
                  }
              }
              """
          )
        );
    }

    @Test
    void objectNodeMethods() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.JsonNode;
              import com.fasterxml.jackson.databind.node.ObjectNode;
              import java.util.Iterator;
              import java.util.List;
              import java.util.Map;

              class Test {
                  void test(ObjectNode node) {
                      String text = node.asText();
                      Iterator<JsonNode> elements = node.elements();
                      Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
                      Iterator<String> names = node.fieldNames();
                      List<String> textValues = node.findValuesAsText("mango");
                      boolean isContainer = node.isContainerNode();
                      boolean isString = node.isTextual();
                      String textValue = node.textValue();
                      var modifiedNode = node.with("pineapple");
                  }
              }
              """,
            """
              import tools.jackson.databind.JsonNode;
              import tools.jackson.databind.node.ObjectNode;
              import java.util.Iterator;
              import java.util.List;
              import java.util.Map;

              class Test {
                  void test(ObjectNode node) {
                      String text = node.asString();
                      Iterator<JsonNode> elements = node.values().iterator();
                      Iterator<Map.Entry<String, JsonNode>> fields = node.properties().iterator();
                      Iterator<String> names = node.propertyNames().iterator();
                      List<String> textValues = node.findValuesAsString("mango");
                      boolean isContainer = node.isContainer();
                      boolean isString = node.isString();
                      String textValue = node.stringValue(null);
                      var modifiedNode = node.withObject("pineapple");
                  }
              }
              """
          )
        );
    }

    @Issue("https://github.com/openrewrite/rewrite-jackson/issues/144")
    @Test
    void jsonNodeAsTextVersusTextValue() {
        // asText() coerces (null node -> ""), textValue() does not (null node -> null);
        // Jackson 3 preserves this distinction as asString() and stringValue(null),
        // as stringValue() without a default throws for nodes that are not strings. See gh-144.
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.JsonNode;

              class Test {
                  void test(JsonNode node) {
                      String coerced = node.asText();
                      String exact = node.textValue();
                  }
              }
              """,
            """
              import tools.jackson.databind.JsonNode;

              class Test {
                  void test(JsonNode node) {
                      String coerced = node.asString();
                      String exact = node.stringValue(null);
                  }
              }
              """
          )
        );
    }

    @Test
    void textValueOnChainedNodeKeepsReturningNull() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.JsonNode;

              class CyberarkVaultTestResource {
                  String token(JsonNode node) {
                      return node.get("token").textValue();
                  }
              }
              """,
            """
              import tools.jackson.databind.JsonNode;

              class CyberarkVaultTestResource {
                  String token(JsonNode node) {
                      return node.get("token").stringValue(null);
                  }
              }
              """
          )
        );
    }

    @Test
    void referenceGetFieldName() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.exc.InvalidFormatException;

              class Test {
                  String test(InvalidFormatException ife) {
                      return ife.getPath().isEmpty() ? "unknown" :
                          ife.getPath().get(ife.getPath().size() - 1).getFieldName();
                  }
              }
              """,
            """
              import tools.jackson.databind.exc.InvalidFormatException;

              class Test {
                  String test(InvalidFormatException ife) {
                      return ife.getPath().isEmpty() ? "unknown" :
                          ife.getPath().get(ife.getPath().size() - 1).getPropertyName();
                  }
              }
              """
          )
        );
    }

    @Test
    void objectNodePutJsonNode() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.JsonNode;
              import com.fasterxml.jackson.databind.node.ObjectNode;

              class Test {
                  void test(ObjectNode node, JsonNode value) {
                      node.put("key", value);
                  }
              }
              """,
            """
              import tools.jackson.databind.JsonNode;
              import tools.jackson.databind.node.ObjectNode;

              class Test {
                  void test(ObjectNode node, JsonNode value) {
                      node.set("key", value);
                  }
              }
              """
          )
        );
    }

    @Test
    void objectNodePutAll() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.JsonNode;
              import com.fasterxml.jackson.databind.node.ObjectNode;
              import java.util.Map;

              class Test {
                  void test(ObjectNode node, ObjectNode other, Map<String, JsonNode> map) {
                      node.putAll(other);
                      node.putAll(map);
                  }
              }
              """,
            """
              import tools.jackson.databind.JsonNode;
              import tools.jackson.databind.node.ObjectNode;
              import java.util.Map;

              class Test {
                  void test(ObjectNode node, ObjectNode other, Map<String, JsonNode> map) {
                      node.setAll(other);
                      node.setAll(map);
                  }
              }
              """
          )
        );
    }

    @Test
    void objectNodePutPrimitiveUnchanged() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.node.ObjectNode;

              class Test {
                  void test(ObjectNode node) {
                      node.put("key", 42);
                      node.put("key", "value");
                      node.put("key", true);
                      node.put("key", 3.14);
                  }
              }
              """,
            """
              import tools.jackson.databind.node.ObjectNode;

              class Test {
                  void test(ObjectNode node) {
                      node.put("key", 42);
                      node.put("key", "value");
                      node.put("key", true);
                      node.put("key", 3.14);
                  }
              }
              """
          )
        );
    }

    @Test
    void serializerProviderDefaultSerializeMethods() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.core.JsonGenerator;
              import com.fasterxml.jackson.databind.SerializerProvider;
              import com.fasterxml.jackson.databind.ser.std.StdSerializer;

              import java.io.IOException;
              import java.util.List;

              class ListSerializer extends StdSerializer<List<Object>> {
                  ListSerializer() {
                      super(List.class, false);
                  }

                  @Override
                  public void serialize(List<Object> value, JsonGenerator gen, SerializerProvider provider) throws IOException {
                      gen.writeStartObject();
                      provider.defaultSerializeField("first", value.get(0), gen);
                      gen.writeFieldName("rest");
                      gen.writeStartArray();
                      for (Object text : value) {
                          provider.defaultSerializeValue(text, gen);
                      }
                      gen.writeEndArray();
                      gen.writeFieldName("none");
                      provider.defaultSerializeNull(gen);
                      gen.writeEndObject();
                  }
              }
              """,
            """
              import tools.jackson.core.JsonGenerator;
              import tools.jackson.databind.ser.std.StdSerializer;
              import tools.jackson.databind.SerializationContext;

              import java.util.List;

              class ListSerializer extends StdSerializer<List<Object>> {
                  ListSerializer() {
                      super(List.class, false);
                  }

                  @Override
                  public void serialize(List<Object> value, JsonGenerator gen, SerializationContext provider) {
                      gen.writeStartObject();
                      provider.defaultSerializeProperty("first", value.get(0), gen);
                      gen.writeName("rest");
                      gen.writeStartArray();
                      for (Object text : value) {
                          provider.writeValue(gen, text);
                      }
                      gen.writeEndArray();
                      gen.writeName("none");
                      provider.defaultSerializeNullValue(gen);
                      gen.writeEndObject();
                  }
              }
              """
          )
        );
    }

    @Test
    void serializerProviderFindValueSerializerWithProperty() {
        rewriteRun(
          //language=java
          java(
            """
              import com.fasterxml.jackson.databind.BeanProperty;
              import com.fasterxml.jackson.databind.JsonMappingException;
              import com.fasterxml.jackson.databind.JsonSerializer;
              import com.fasterxml.jackson.databind.SerializerProvider;

              class Test {
                  JsonSerializer<Object> find(SerializerProvider serializerProvider, BeanProperty beanProperty) throws JsonMappingException {
                      if (beanProperty == null) {
                          return serializerProvider.findValueSerializer(String.class);
                      }
                      if (beanProperty.getType().isPrimitive()) {
                          return serializerProvider.findValueSerializer(beanProperty.getType().getRawClass(), beanProperty);
                      }
                      return serializerProvider.findValueSerializer(beanProperty.getType(), beanProperty);
                  }
              }
              """,
            """
              import tools.jackson.databind.BeanProperty;
              import tools.jackson.databind.DatabindException;
              import tools.jackson.databind.SerializationContext;
              import tools.jackson.databind.ValueSerializer;

              class Test {
                  ValueSerializer<Object> find(SerializationContext serializerProvider, BeanProperty beanProperty) throws DatabindException {
                      if (beanProperty == null) {
                          return serializerProvider.findValueSerializer(String.class);
                      }
                      if (beanProperty.getType().isPrimitive()) {
                          return serializerProvider.findContentValueSerializer(beanProperty.getType().getRawClass(), beanProperty);
                      }
                      return serializerProvider.findContentValueSerializer(beanProperty.getType(), beanProperty);
                  }
              }
              """
          )
        );
    }
}
