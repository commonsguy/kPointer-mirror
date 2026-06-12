package com.commonsware.kpointer.kxs

import com.commonsware.kpointer.KPointer
import com.commonsware.kpointer.adapter.get
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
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
      test("root") { underTest ->
        (underTest.asKpaList().get(KPointer.ROOT) as JsonArrayAdapter).backing shouldBeSameInstanceAs underTest
      }

      test("first level") { underTest ->
        val adapter = underTest.asKpaList()
        adapter.get(KPointer.from("/0"))?.let { it as JsonPrimitiveAdapter }?.backing?.jsonPrimitive?.boolean shouldBe
          true
        adapter.get(KPointer.from("/1"))?.let { it as JsonPrimitiveAdapter }?.backing?.jsonPrimitive?.boolean shouldBe
          false
        adapter
          .get(KPointer.from("/2"))
          ?.let { it as JsonPrimitiveAdapter }
          ?.backing
          ?.jsonPrimitive
          ?.contentOrNull shouldBe null
        adapter.get(KPointer.from("/3"))?.let { it as JsonPrimitiveAdapter }?.backing?.jsonPrimitive?.content shouldBe
          "whatever"
        adapter.get(KPointer.from("/4"))?.let { it as JsonPrimitiveAdapter }?.backing?.jsonPrimitive?.int shouldBe 1337
        adapter.get(KPointer.from("/5"))?.let { it as JsonPrimitiveAdapter }?.backing?.jsonPrimitive?.float shouldBe
          3.14159f
        adapter.get(KPointer.from("/6"))?.let { it as JsonPrimitiveAdapter }?.backing?.jsonPrimitive?.double shouldBe
          2.71828
        adapter.get(KPointer.from("/7")).shouldBeInstanceOf<JsonObjectAdapter>()
        adapter.get(KPointer.from("/8")).shouldBeInstanceOf<JsonArrayAdapter>()
      }

      test("second level") { underTest ->
        val adapter = underTest.asKpaList()
        (0..6).forEach { shouldThrow<IllegalStateException> { adapter.get(KPointer.from("/$it/foo")) } }

        (adapter.get(KPointer.from("/7")) as JsonObjectAdapter).backing["booleanTrue"]?.jsonPrimitive?.boolean shouldBe
          true
        (adapter.get(KPointer.from("/7")) as JsonObjectAdapter).backing["booleanFalse"]?.jsonPrimitive?.boolean shouldBe
          false
        (adapter.get(KPointer.from("/7")) as JsonObjectAdapter).backing["string"]?.jsonPrimitive?.content shouldBe
          "hello"
        (adapter.get(KPointer.from("/7")) as JsonObjectAdapter).backing["null"]?.jsonPrimitive?.contentOrNull shouldBe
          null
        (adapter.get(KPointer.from("/7")) as JsonObjectAdapter).backing["int"]?.jsonPrimitive?.int shouldBe 1337
        (adapter.get(KPointer.from("/7")) as JsonObjectAdapter).backing["float"]?.jsonPrimitive?.float shouldBe 3.14159f
        (adapter.get(KPointer.from("/7")) as JsonObjectAdapter).backing["double"]?.jsonPrimitive?.double shouldBe
          2.71828

        (1..10).forEach { index ->
          (adapter.get(KPointer.from("/8")) as JsonArrayAdapter).backing[index - 1].jsonPrimitive.int shouldBe index
        }
      }

      test("invalid access") { underTest ->
        val adapter = underTest.asKpaList()
        shouldThrow<IllegalStateException> { adapter.get(KPointer.from("/thisIsNotAnInteger")) }
        shouldThrow<IllegalStateException> { adapter.get(KPointer.from("/-1")) }
        shouldThrow<IndexOutOfBoundsException> { adapter.get(KPointer.from("/1337")) }
      }
    }
}
