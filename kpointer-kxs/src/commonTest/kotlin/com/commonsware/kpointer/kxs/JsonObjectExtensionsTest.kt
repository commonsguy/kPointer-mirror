package com.commonsware.kpointer.kxs

import com.commonsware.kpointer.KPointer
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlinx.serialization.json.JsonObject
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
      test("root") { underTest -> (underTest[KPointer.ROOT] as JsonObject) shouldBeSameInstanceAs underTest }

      test("first level") { underTest ->
        underTest[KPointer.from("/booleanTrue")]?.jsonPrimitive?.boolean shouldBe true
        underTest[KPointer.from("/booleanFalse")]?.jsonPrimitive?.boolean shouldBe false
        underTest[KPointer.from("/string")]?.jsonPrimitive?.content shouldBe "hello"
        underTest[KPointer.from("/null")]?.jsonPrimitive?.contentOrNull shouldBe null
        underTest[KPointer.from("/int")]?.jsonPrimitive?.int shouldBe 1337
        underTest[KPointer.from("/float")]?.jsonPrimitive?.float shouldBe 3.14159f
        underTest[KPointer.from("/double")]?.jsonPrimitive?.double shouldBe 2.71828
        underTest.arrayAt("/array") shouldNotBe null
        underTest.objectAt("/object") shouldNotBe null
      }

      test("second level") { underTest ->
        shouldThrow<IllegalStateException> { underTest[KPointer.from("/booleanTrue/0")] }
        shouldThrow<IllegalStateException> { underTest[KPointer.from("/booleanFalse/0")] }
        shouldThrow<IllegalStateException> { underTest[KPointer.from("/string/0")] }
        shouldThrow<IllegalStateException> { underTest[KPointer.from("/null/0")] }
        shouldThrow<IllegalStateException> { underTest[KPointer.from("/int/0")] }
        shouldThrow<IllegalStateException> { underTest[KPointer.from("/float/0")] }
        shouldThrow<IllegalStateException> { underTest[KPointer.from("/double/0")] }

        underTest.objectAt("/object")?.get("booleanTrue")?.jsonPrimitive?.boolean shouldBe true
        underTest.objectAt("/object")?.get("booleanFalse")?.jsonPrimitive?.boolean shouldBe false
        underTest.objectAt("/object")?.get("string")?.jsonPrimitive?.content shouldBe "hello"
        underTest.objectAt("/object")?.get("null")?.jsonPrimitive?.contentOrNull shouldBe null
        underTest.objectAt("/object")?.get("int")?.jsonPrimitive?.int shouldBe 1337
        underTest.objectAt("/object")?.get("float")?.jsonPrimitive?.float shouldBe 3.14159f
        underTest.objectAt("/object")?.get("double")?.jsonPrimitive?.double shouldBe 2.71828
      }

      test("third level") { underTest ->
        (0..9).forEach { index ->
          underTest.objectAt("/array/$index")?.get("booleanTrue")?.jsonPrimitive?.boolean shouldBe true
          underTest.objectAt("/array/$index")?.get("booleanFalse")?.jsonPrimitive?.boolean shouldBe false
          underTest.objectAt("/array/$index")?.get("string")?.jsonPrimitive?.content shouldBe "hello"
          underTest.objectAt("/array/$index")?.get("null")?.jsonPrimitive?.contentOrNull shouldBe null
          underTest.objectAt("/array/$index")?.get("int")?.jsonPrimitive?.int shouldBe 1337
          underTest.objectAt("/array/$index")?.get("float")?.jsonPrimitive?.float shouldBe 3.14159f
          underTest.objectAt("/array/$index")?.get("double")?.jsonPrimitive?.double shouldBe 2.71828
        }
      }
    }
}
