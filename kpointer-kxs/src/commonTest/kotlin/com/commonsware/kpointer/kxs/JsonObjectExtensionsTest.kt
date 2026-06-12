package com.commonsware.kpointer.kxs

import com.commonsware.kpointer.KPointer
import com.commonsware.kpointer.adapter.get
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

internal fun JsonObjectBuilder.putPrimitives() {
  put("booleanTrue", true)
  put("booleanFalse", false)
  put("string", "hello")
  put("null", null)
  put("int", 1337)
  put("float", 3.14159f)
  put("double", 2.71828)
}

val JsonObjectExtensionsSuite by testSuite {
  testFixture {
      buildJsonObject {
        putPrimitives()
        putJsonArray("array") { repeat(10) { add(buildJsonObject { putPrimitives() }) } }
        putJsonObject("object") { putPrimitives() }
      }
    }
    .asParameterForEach {
      test("root") { underTest ->
        (underTest.asKpaStruct()[KPointer.ROOT] as JsonObjectAdapter).backing shouldBeSameInstanceAs underTest
      }

      test("first level") { underTest ->
        val adapter = underTest.asKpaStruct()
        adapter[KPointer.from("/booleanTrue")]
          ?.let { it as JsonPrimitiveAdapter }
          ?.backing
          ?.jsonPrimitive
          ?.boolean shouldBe true
        adapter[KPointer.from("/booleanFalse")]
          ?.let { it as JsonPrimitiveAdapter }
          ?.backing
          ?.jsonPrimitive
          ?.boolean shouldBe false
        adapter[KPointer.from("/string")]?.let { it as JsonPrimitiveAdapter }?.backing?.jsonPrimitive?.content shouldBe
          "hello"
        adapter[KPointer.from("/null")]
          ?.let { it as JsonPrimitiveAdapter }
          ?.backing
          ?.jsonPrimitive
          ?.contentOrNull shouldBe null
        adapter[KPointer.from("/int")]?.let { it as JsonPrimitiveAdapter }?.backing?.jsonPrimitive?.int shouldBe 1337
        adapter[KPointer.from("/float")]?.let { it as JsonPrimitiveAdapter }?.backing?.jsonPrimitive?.float shouldBe
          3.14159f
        adapter[KPointer.from("/double")]?.let { it as JsonPrimitiveAdapter }?.backing?.jsonPrimitive?.double shouldBe
          2.71828
        adapter[KPointer.from("/array")].shouldBeInstanceOf<JsonArrayAdapter>()
        adapter[KPointer.from("/object")].shouldBeInstanceOf<JsonObjectAdapter>()
      }

      test("second level") { underTest ->
        val adapter = underTest.asKpaStruct()
        shouldThrow<IllegalStateException> { adapter[KPointer.from("/booleanTrue/0")] }
        shouldThrow<IllegalStateException> { adapter[KPointer.from("/booleanFalse/0")] }
        shouldThrow<IllegalStateException> { adapter[KPointer.from("/string/0")] }
        shouldThrow<IllegalStateException> { adapter[KPointer.from("/null/0")] }
        shouldThrow<IllegalStateException> { adapter[KPointer.from("/int/0")] }
        shouldThrow<IllegalStateException> { adapter[KPointer.from("/float/0")] }
        shouldThrow<IllegalStateException> { adapter[KPointer.from("/double/0")] }

        (adapter[KPointer.from("/object")] as JsonObjectAdapter).backing["booleanTrue"]?.jsonPrimitive?.boolean shouldBe
          true
        (adapter[KPointer.from("/object")] as JsonObjectAdapter)
          .backing["booleanFalse"]
          ?.jsonPrimitive
          ?.boolean shouldBe false
        (adapter[KPointer.from("/object")] as JsonObjectAdapter).backing["string"]?.jsonPrimitive?.content shouldBe
          "hello"
        (adapter[KPointer.from("/object")] as JsonObjectAdapter).backing["null"]?.jsonPrimitive?.contentOrNull shouldBe
          null
        (adapter[KPointer.from("/object")] as JsonObjectAdapter).backing["int"]?.jsonPrimitive?.int shouldBe 1337
        (adapter[KPointer.from("/object")] as JsonObjectAdapter).backing["float"]?.jsonPrimitive?.float shouldBe
          3.14159f
        (adapter[KPointer.from("/object")] as JsonObjectAdapter).backing["double"]?.jsonPrimitive?.double shouldBe
          2.71828
      }

      test("third level") { underTest ->
        val adapter = underTest.asKpaStruct()
        (0..9).forEach { index ->
          (adapter[KPointer.from("/array/$index")] as JsonObjectAdapter)
            .backing["booleanTrue"]
            ?.jsonPrimitive
            ?.boolean shouldBe true
          (adapter[KPointer.from("/array/$index")] as JsonObjectAdapter)
            .backing["booleanFalse"]
            ?.jsonPrimitive
            ?.boolean shouldBe false
          (adapter[KPointer.from("/array/$index")] as JsonObjectAdapter)
            .backing["string"]
            ?.jsonPrimitive
            ?.content shouldBe "hello"
          (adapter[KPointer.from("/array/$index")] as JsonObjectAdapter)
            .backing["null"]
            ?.jsonPrimitive
            ?.contentOrNull shouldBe null
          (adapter[KPointer.from("/array/$index")] as JsonObjectAdapter).backing["int"]?.jsonPrimitive?.int shouldBe
            1337
          (adapter[KPointer.from("/array/$index")] as JsonObjectAdapter).backing["float"]?.jsonPrimitive?.float shouldBe
            3.14159f
          (adapter[KPointer.from("/array/$index")] as JsonObjectAdapter)
            .backing["double"]
            ?.jsonPrimitive
            ?.double shouldBe 2.71828
        }
      }
    }
}
