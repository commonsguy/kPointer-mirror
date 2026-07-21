package com.commonsware.kpointer.kxs

import com.commonsware.kpointer.KPointer
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

private val sampleObject: JsonObject = buildJsonObject {
  put("name", "Alice")
  put("age", 30)
  put("nullField", JsonNull)
  putJsonObject("address") { put("city", "Springfield") }
  putJsonArray("tags") {
    add("admin")
    add("editor")
  }
}

private val sampleArray: JsonArray = buildJsonArray {
  add("first")
  add(JsonNull)
  addJsonObject { put("k", "v") }
}

val PointerExtensionsSuite by testSuite {
  testSuite("JsonElement.get(KPointer)") {
    test("returns receiver for ROOT on JsonObject") {
      (sampleObject[KPointer.ROOT] as JsonObject) shouldBeSameInstanceAs sampleObject
    }
    test("returns receiver for ROOT on JsonArray") {
      (sampleArray[KPointer.ROOT] as JsonArray) shouldBeSameInstanceAs sampleArray
    }
    test("navigates into JsonArray with index") {
      (sampleArray[KPointer.from("/0")] as JsonPrimitive).content shouldBe "first"
    }
    test("returns JsonNull from JsonArray index") { sampleArray[KPointer.from("/1")] shouldBe JsonNull }
    test("navigates into JsonObject inside JsonArray") {
      (sampleArray[KPointer.from("/2/k")] as JsonPrimitive).content shouldBe "v"
    }
    test("returns receiver for ROOT on JsonPrimitive") {
      val p: JsonElement = JsonPrimitive("x")
      p[KPointer.ROOT] shouldBeSameInstanceAs p
    }
    test("navigates into JsonObject") {
      (sampleObject[KPointer.from("/name")] as JsonPrimitive).content shouldBe "Alice"
    }
    test("navigates into nested JsonObject") {
      (sampleObject[KPointer.from("/address/city")] as JsonPrimitive).content shouldBe "Springfield"
    }
    test("navigates into JsonArray inside a JsonObject") {
      (sampleObject[KPointer.from("/tags/1")] as JsonPrimitive).content shouldBe "editor"
    }
    test("returns null for absent key in JsonObject") { sampleObject[KPointer.from("/missing")] shouldBe null }
    test("returns null for absent key inside nested JsonObject in JsonArray") {
      sampleArray[KPointer.from("/2/missing")] shouldBe null
    }
    test("throws when navigating through a primitive in JsonObject") {
      shouldThrow<IllegalStateException> { sampleObject[KPointer.from("/name/x")] }
    }
    test("throws when navigating into a non-root pointer on a JsonPrimitive") {
      val p: JsonElement = JsonPrimitive(1)
      shouldThrow<IllegalStateException> { p[KPointer.from("/a")] }
    }
    test("returns JsonNull (not null) for a path resolving to JsonNull") {
      sampleObject[KPointer.from("/nullField")] shouldBe JsonNull
    }
  }

  testSuite("JsonElement.contains(KPointer)") {
    test("ROOT contains is true for object") { sampleObject.contains(KPointer.ROOT) shouldBe true }
    test("ROOT contains is true for array") { sampleArray.contains(KPointer.ROOT) shouldBe true }
    test("ROOT contains is true for primitive") {
      val p: JsonElement = JsonPrimitive(1)
      p.contains(KPointer.ROOT) shouldBe true
    }
    test("non-root contains is false for primitive") {
      val p: JsonElement = JsonPrimitive(1)
      p.contains(KPointer.from("/a")) shouldBe false
    }
    test("contains true for present key") { sampleObject.contains(KPointer.from("/name")) shouldBe true }
    test("contains true for JsonNull value") { sampleObject.contains(KPointer.from("/nullField")) shouldBe true }
    test("contains false for absent key") { sampleObject.contains(KPointer.from("/missing")) shouldBe false }
    test("contains true for present array index") { sampleArray.contains(KPointer.from("/1")) shouldBe true }
    test("contains false for out-of-bounds array index") { sampleArray.contains(KPointer.from("/99")) shouldBe false }
    test("contains supports the in operator") { (KPointer.from("/name") in sampleObject) shouldBe true }
    test("contains false when array access throws for non-integer segment") {
      (KPointer.from("/notAnInt") in sampleArray) shouldBe false
    }
  }

  testSuite("JsonElement.elementAt") {
    test("KPointer overload matches get(KPointer)") {
      sampleObject.elementAt(KPointer.from("/name")) shouldBe sampleObject[KPointer.from("/name")]
    }
    test("String overload parses via KPointer.from") {
      (sampleObject.elementAt("/address/city") as JsonPrimitive).content shouldBe "Springfield"
    }
    test("String overload returns null for absent path") { sampleObject.elementAt("/missing") shouldBe null }
    test("String overload propagates parse errors") {
      // Dot-notation is accepted; "/missing/segment/" with empty trailing segment is rejected later.
      // Use an invalid relative-pointer-shaped string (starts with a digit).
      shouldThrow<IllegalArgumentException> { sampleObject.elementAt("..foo") }
    }
  }

  testSuite("JsonElement.objectAt") {
    test("returns nested JsonObject") {
      sampleObject.objectAt("/address") shouldBe buildJsonObject { put("city", "Springfield") }
    }
    test("returns null for absent path") { sampleObject.objectAt("/missing") shouldBe null }
    test("throws when path resolves to JsonArray") {
      shouldThrow<IllegalArgumentException> { sampleObject.objectAt("/tags") }
    }
    test("throws when path resolves to primitive") {
      shouldThrow<IllegalArgumentException> { sampleObject.objectAt("/name") }
    }
    test("throws when path resolves to JsonNull") {
      shouldThrow<IllegalArgumentException> { sampleObject.objectAt("/nullField") }
    }
    test("KPointer overload behaves the same") {
      sampleObject.objectAt(KPointer.from("/address")) shouldBe sampleObject.objectAt("/address")
    }
  }

  testSuite("JsonElement.arrayAt") {
    test("returns nested JsonArray") {
      sampleObject.arrayAt("/tags") shouldBe
        buildJsonArray {
          add("admin")
          add("editor")
        }
    }
    test("returns null for absent path") { sampleObject.arrayAt("/missing") shouldBe null }
    test("throws when path resolves to JsonObject") {
      shouldThrow<IllegalArgumentException> { sampleObject.arrayAt("/address") }
    }
    test("throws when path resolves to primitive") {
      shouldThrow<IllegalArgumentException> { sampleObject.arrayAt("/name") }
    }
    test("throws when path resolves to JsonNull") {
      shouldThrow<IllegalArgumentException> { sampleObject.arrayAt("/nullField") }
    }
    test("KPointer overload behaves the same") {
      sampleObject.arrayAt(KPointer.from("/tags")) shouldBe sampleObject.arrayAt("/tags")
    }
  }

  testSuite("JsonElement.primitiveAt") {
    test("returns String primitive") { sampleObject.primitiveAt("/name")?.content shouldBe "Alice" }
    test("returns Int primitive") { sampleObject.primitiveAt("/age")?.int shouldBe 30 }
    test("returns JsonNull as a JsonPrimitive") { sampleObject.primitiveAt("/nullField") shouldBe JsonNull }
    test("returns null for absent path") { sampleObject.primitiveAt("/missing") shouldBe null }
    test("throws when path resolves to JsonObject") {
      shouldThrow<IllegalArgumentException> { sampleObject.primitiveAt("/address") }
    }
    test("throws when path resolves to JsonArray") {
      shouldThrow<IllegalArgumentException> { sampleObject.primitiveAt("/tags") }
    }
    test("KPointer overload behaves the same") {
      sampleObject.primitiveAt(KPointer.from("/name")) shouldBe sampleObject.primitiveAt("/name")
    }
  }

  testSuite("KPointer.fromJsPath resolution") {
    test("bare identifier resolves the same as the equivalent RFC 6901 pointer") {
      sampleObject[KPointer.fromJsPath("name")] shouldBe sampleObject[KPointer.from("/name")]
    }
    test("dot-separated path resolves the same as the equivalent RFC 6901 pointer") {
      sampleObject[KPointer.fromJsPath("address.city")] shouldBe sampleObject[KPointer.from("/address/city")]
    }
    test("numeric bracket index resolves the same as the equivalent RFC 6901 pointer") {
      sampleObject[KPointer.fromJsPath("tags[1]")] shouldBe sampleObject[KPointer.from("/tags/1")]
    }
  }

  testSuite("JsonObject.mutate") {
    test("returns a JsonObject (concrete type preserved)") {
      val result = buildJsonObject { put("a", 1) }.mutate { "/a" to 2 }
      result.shouldBeInstanceOf<JsonObject>()
      result["a"]?.jsonPrimitive?.int shouldBe 2
    }
    test("empty block returns a new equal JsonObject") {
      val original = buildJsonObject { put("a", 1) }
      val result = original.mutate {}
      result shouldBe original
    }
    test("supports remove and set in the same block") {
      val result =
        buildJsonObject {
            put("a", 1)
            put("b", 2)
          }
          .mutate {
            remove("/a")
            "/b" to 99
          }
      result shouldBe buildJsonObject { put("b", 99) }
    }
  }

  testSuite("JsonArray.mutate") {
    test("returns a JsonArray (concrete type preserved)") {
      val result = buildJsonArray { add("x") }.mutate { "/0" to "y" }
      result.shouldBeInstanceOf<JsonArray>()
      (result[0] as JsonPrimitive).content shouldBe "y"
    }
    test("supports append via '-' segment") {
      val result = buildJsonArray { add("a") }.mutate { "/-" to "b" }
      result shouldBe
        buildJsonArray {
          add("a")
          add("b")
        }
    }
  }
}
