package com.commonsware.kpointer.kxs

import com.commonsware.kpointer.adapter.SimplePrimitive
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

val AdaptersSuite by testSuite {
  testSuite("JsonObjectAdapter") {
    val adapter = JsonObjectAdapter(buildJsonObject { put("key", "value") })

    test("get returns non-null for present key") { adapter.get("key").shouldBeInstanceOf<JsonPrimitiveAdapter>() }

    test("get returns null for absent key") { adapter.get("missing") shouldBe null }

    test("contains returns true for present key") { adapter.contains("key") shouldBe true }

    test("contains returns false for absent key") { adapter.contains("missing") shouldBe false }

    test("keys returns all keys") {
      val twoKey =
        JsonObjectAdapter(
          buildJsonObject {
            put("a", 1)
            put("b", 2)
          }
        )

      twoKey.keys shouldBe setOf("a", "b")
    }
  }

  testSuite("JsonArrayAdapter") {
    test("size returns element count") {
      val adapter =
        JsonArrayAdapter(
          buildJsonArray {
            add(1)
            add(2)
            add(3)
          }
        )

      adapter.size shouldBe 3
    }
  }

  testSuite("KpaElement.toJsonElement") {
    test("returns backing for JsonObjectAdapter") {
      val jsonObject = buildJsonObject { put("key", "value") }
      val adapter = JsonObjectAdapter(jsonObject)

      adapter.toJsonElement() shouldBeSameInstanceAs jsonObject
    }

    test("returns backing for JsonArrayAdapter") {
      val jsonArray = buildJsonArray { add(1) }
      val adapter = JsonArrayAdapter(jsonArray)

      adapter.toJsonElement() shouldBeSameInstanceAs jsonArray
    }

    test("returns backing for JsonPrimitiveAdapter") {
      val primitive = JsonPrimitive("x")
      val adapter = JsonPrimitiveAdapter(primitive)

      adapter.toJsonElement() shouldBeSameInstanceAs primitive
    }

    test("throws for non-kxs KpaElement") {
      shouldThrow<IllegalStateException> { SimplePrimitive("x").toJsonElement() }
    }
  }
}
