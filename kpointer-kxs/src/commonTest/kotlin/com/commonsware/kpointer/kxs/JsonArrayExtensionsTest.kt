package com.commonsware.kpointer.kxs

import com.commonsware.kpointer.KPointer
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.add
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive

val JsonArrayExtensionsSuite by testSuite {
  testFixture {
      buildJsonArray {
        add(true)
        add(false)
        add(null)
        add("whatever")
        add(1337)
        add(3.14159f)
        add(2.71828)

        add(buildJsonObject { putPrimitives() })

        add(buildJsonArray { (1..10).forEach { add(it) } })
      }
    }
    .asParameterForEach {
      test("root") { underTest -> (underTest[KPointer.ROOT] as JsonArray) shouldBeSameInstanceAs underTest }

      test("first level") { underTest ->
        underTest[KPointer.from("/0")]?.jsonPrimitive?.boolean shouldBe true
        underTest[KPointer.from("/1")]?.jsonPrimitive?.boolean shouldBe false
        underTest[KPointer.from("/2")]?.jsonPrimitive?.contentOrNull shouldBe null
        underTest[KPointer.from("/3")]?.jsonPrimitive?.content shouldBe "whatever"
        underTest[KPointer.from("/4")]?.jsonPrimitive?.int shouldBe 1337
        underTest[KPointer.from("/5")]?.jsonPrimitive?.float shouldBe 3.14159f
        underTest[KPointer.from("/6")]?.jsonPrimitive?.double shouldBe 2.71828
        underTest.objectAt("/7") shouldNotBe null
        underTest.arrayAt("/8") shouldNotBe null
      }

      test("second level") { underTest ->
        (0..6).forEach { shouldThrow<IllegalStateException> { underTest[KPointer.from("/$it/foo")] } }

        underTest.objectAt("/7")?.get("booleanTrue")?.jsonPrimitive?.boolean shouldBe true
        underTest.objectAt("/7")?.get("booleanFalse")?.jsonPrimitive?.boolean shouldBe false
        underTest.objectAt("/7")?.get("string")?.jsonPrimitive?.content shouldBe "hello"
        underTest.objectAt("/7")?.get("null")?.jsonPrimitive?.contentOrNull shouldBe null
        underTest.objectAt("/7")?.get("int")?.jsonPrimitive?.int shouldBe 1337
        underTest.objectAt("/7")?.get("float")?.jsonPrimitive?.float shouldBe 3.14159f
        underTest.objectAt("/7")?.get("double")?.jsonPrimitive?.double shouldBe 2.71828

        (1..10).forEach { index -> underTest.arrayAt("/8")?.get(index - 1)?.jsonPrimitive?.int shouldBe index }
      }

      test("invalid access") { underTest ->
        shouldThrow<IllegalStateException> { underTest[KPointer.from("/thisIsNotAnInteger")] }
        shouldThrow<IllegalStateException> { underTest[KPointer.from("/-1")] }
        shouldThrow<IndexOutOfBoundsException> { underTest[KPointer.from("/1337")] }
      }
    }
}
