package com.commonsware.kpointer.kxs

import com.commonsware.kpointer.KPointer
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldNotBeSameInstanceAs
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

val JsonArrayMutationScopeSuite by testSuite {
  test("empty lambda returns new equal instance") {
    val original = buildJsonArray {
      add("a")
      add("b")
    }
    val result = original.mutate {}
    result shouldBe original
    result shouldNotBeSameInstanceAs original
  }

  test("replace String leaf") {
    val result =
      buildJsonArray {
          add("a")
          add("b")
        }
        .mutate { "/0" to "x" }
    result shouldBe
      buildJsonArray {
        add("x")
        add("b")
      }
  }

  test("replace Boolean leaf") {
    val result = buildJsonArray { add(false) }.mutate { "/0" to true }
    result[0].jsonPrimitive.boolean shouldBe true
  }

  test("replace Int leaf") {
    val result = buildJsonArray { add(0) }.mutate { "/0" to 42 }
    result[0].jsonPrimitive.int shouldBe 42
  }

  test("replace Long leaf") {
    val result = buildJsonArray { add(0L) }.mutate { "/0" to 99L }
    result[0].jsonPrimitive.long shouldBe 99L
  }

  test("replace Float leaf") {
    val result = buildJsonArray { add(0f) }.mutate { "/0" to 1.5f }
    result[0].jsonPrimitive.float shouldBe 1.5f
  }

  test("replace Double leaf") {
    val result = buildJsonArray { add(0.0) }.mutate { "/0" to 3.14 }
    result[0].jsonPrimitive.double shouldBe 3.14
  }

  test("replace null leaf") {
    val result = buildJsonArray { add("a") }.mutate { "/0" to null }
    result[0].jsonPrimitive.contentOrNull shouldBe null
  }

  test("replace via JsonElement variable") {
    val elem: JsonElement = JsonPrimitive("hello")
    val result = buildJsonArray { add("a") }.mutate { "/0" to elem.toKpaElement() }
    result[0].jsonPrimitive.content shouldBe "hello"
  }

  test("replace via JsonNull typed as JsonElement") {
    val elem: JsonElement = JsonNull
    val result = buildJsonArray { add("a") }.mutate { "/0" to elem.toKpaElement() }
    result[0].jsonPrimitive.contentOrNull shouldBe null
  }

  test("replace leaf with JsonObject") {
    val obj = buildJsonObject { put("k", "v") }
    val result = buildJsonArray { add("placeholder") }.mutate { "/0" to obj.toKpaElement() }
    result[0].jsonObject shouldBe obj
  }

  test("replace leaf with JsonArray") {
    val inner = buildJsonArray {
      add(1)
      add(2)
    }
    val result = buildJsonArray { add("placeholder") }.mutate { "/0" to inner.toKpaElement() }
    result[0].jsonArray shouldBe inner
  }

  test("navigate through nested JsonObject at intermediate") {
    val result = buildJsonArray { add(buildJsonObject { put("name", "Alice") }) }.mutate { "/0/name" to "Bob" }
    result[0].jsonObject["name"]?.jsonPrimitive?.content shouldBe "Bob"
  }

  test("navigate through nested JsonArray at intermediate") {
    val result =
      buildJsonArray {
          add(
            buildJsonArray {
              add(10)
              add(20)
            }
          )
        }
        .mutate { "/0/1" to 99 }
    result[0].jsonArray[1].jsonPrimitive.int shouldBe 99
  }

  test("navigate through mixed nesting array to object to array") {
    val result =
      buildJsonArray {
          add(
            buildJsonObject {
              putJsonArray("scores") {
                add(1)
                add(2)
                add(3)
              }
            }
          )
        }
        .mutate { "/0/scores/2" to 100 }
    result[0].jsonObject["scores"]?.jsonArray[2]?.jsonPrimitive?.int shouldBe 100
  }

  test("append via dash on non-empty array") {
    val result =
      buildJsonArray {
          add("a")
          add("b")
        }
        .mutate { "/-" to "c" }
    result shouldBe
      buildJsonArray {
        add("a")
        add("b")
        add("c")
      }
  }

  test("append via dash on empty array") {
    val result = buildJsonArray {}.mutate { "/-" to "x" }
    result shouldBe buildJsonArray { add("x") }
  }

  test("two consecutive dash appends") {
    val result =
      buildJsonArray { add("a") }
        .mutate {
          "/-" to "b"
          "/-" to "c"
        }
    result shouldBe
      buildJsonArray {
        add("a")
        add("b")
        add("c")
      }
  }

  test("multiple mutations in single block") {
    val result =
      buildJsonArray {
          add("a")
          add("b")
          add("c")
        }
        .mutate {
          "/0" to "x"
          "/2" to "z"
        }
    result shouldBe
      buildJsonArray {
        add("x")
        add("b")
        add("z")
      }
  }

  test("error: invalid pointer string") {
    // "notAPointer" is valid dot notation but invalid for array mutation (not a non-negative integer)
    shouldThrow<IllegalStateException> { buildJsonArray { add("a") }.mutate { "notAPointer" to "x" } }
  }

  test("error: root pointer") {
    shouldThrow<IllegalArgumentException> { buildJsonArray { add("a") }.mutate { "" to "x" } }
  }

  test("error: dash at non-leaf intermediate position") {
    shouldThrow<IllegalArgumentException> { buildJsonArray { add(buildJsonArray { add(1) }) }.mutate { "/-/0" to 99 } }
  }

  test("error: non-integer non-dash segment at leaf") {
    shouldThrow<IllegalStateException> { buildJsonArray { add("a") }.mutate { "/foo" to "x" } }
  }

  test("error: non-integer segment at intermediate position") {
    shouldThrow<IllegalStateException> {
      buildJsonArray { add(buildJsonObject { put("x", 1) }) }.mutate { "/foo/x" to 2 }
    }
  }

  test("error: negative integer at leaf") {
    shouldThrow<IllegalStateException> { buildJsonArray { add("a") }.mutate { "/-1" to "x" } }
  }

  test("error: out-of-bounds at leaf") {
    shouldThrow<IndexOutOfBoundsException> { buildJsonArray { add("a") }.mutate { "/5" to "x" } }
  }

  test("error: out-of-bounds at intermediate position") {
    shouldThrow<IndexOutOfBoundsException> {
      buildJsonArray { add(buildJsonObject { put("x", 1) }) }.mutate { "/5/x" to 2 }
    }
  }

  test("error: intermediate node is JsonPrimitive") {
    shouldThrow<IllegalStateException> { buildJsonArray { add("a") }.mutate { "/0/x" to "y" } }
  }

  test("error: intermediate node is JsonNull") {
    shouldThrow<IllegalStateException> { buildJsonArray { add(JsonNull) }.mutate { "/0/x" to "y" } }
  }

  test("navigate through nested array then object") {
    val result =
      buildJsonArray { add(buildJsonArray { add(buildJsonObject { put("name", "old") }) }) }
        .mutate { "/0/0/name" to "new" }
    result[0].jsonArray[0].jsonObject["name"]?.jsonPrimitive?.content shouldBe "new"
  }

  test("navigate through 3-level nested arrays") {
    val result =
      buildJsonArray { add(buildJsonArray { add(buildJsonArray { add("old") }) }) }.mutate { "/0/0/0" to "new" }
    result[0].jsonArray[0].jsonArray[0].jsonPrimitive.content shouldBe "new"
  }

  test("error: primitive at intermediate inside nested array") {
    shouldThrow<IllegalStateException> {
      buildJsonArray { add(buildJsonArray { add("primitive") }) }.mutate { "/0/0/x" to "y" }
    }
  }

  test("error: non-integer segment at intermediate inside applyToArray") {
    shouldThrow<IllegalStateException> {
      buildJsonArray { add(buildJsonArray { add("x") }) }.mutate { "/0/foo/0" to "y" }
    }
  }

  test("error: negative integer at intermediate position") {
    shouldThrow<IllegalStateException> {
      buildJsonArray { add(buildJsonObject { put("x", 1) }) }.mutate { "/-1/x" to 2 }
    }
  }

  test("error: negative array index at intermediate inside applyToArray") {
    shouldThrow<IllegalStateException> {
      buildJsonArray { add(buildJsonArray { add("x") }) }.mutate { "/0/-1/0" to "y" }
    }
  }

  // --- remove() tests ---

  test("remove element at depth 1 via String overload") {
    val result =
      buildJsonArray {
          add("a")
          add("b")
          add("c")
        }
        .mutate { remove("/1") }
    result shouldBe
      buildJsonArray {
        add("a")
        add("c")
      }
  }

  test("remove element at depth 1 via KPointer overload") {
    val result =
      buildJsonArray {
          add("a")
          add("b")
          add("c")
        }
        .mutate { remove(KPointer.from("/0")) }
    result shouldBe
      buildJsonArray {
        add("b")
        add("c")
      }
  }

  test("remove key navigating through JsonObject intermediate") {
    val result =
      buildJsonArray {
          add(
            buildJsonObject {
              put("name", "Alice")
              put("temp", "delete")
            }
          )
        }
        .mutate { remove("/0/temp") }
    result shouldBe buildJsonArray { add(buildJsonObject { put("name", "Alice") }) }
  }

  test("remove element navigating through nested JsonArray") {
    val result =
      buildJsonArray {
          add(
            buildJsonArray {
              add("x")
              add("y")
              add("z")
            }
          )
        }
        .mutate { remove("/0/1") }
    result shouldBe
      buildJsonArray {
        add(
          buildJsonArray {
            add("x")
            add("z")
          }
        )
      }
  }

  test("remove two elements in same mutate block") {
    val result =
      buildJsonArray {
          add("a")
          add("b")
          add("c")
        }
        .mutate {
          remove("/2")
          remove("/1")
        }
    result shouldBe buildJsonArray { add("a") }
  }

  test("remove and set in same mutate block") {
    val result =
      buildJsonArray {
          add("a")
          add("b")
          add("c")
        }
        .mutate {
          remove("/1")
          "/0" to "updated"
        }
    result shouldBe
      buildJsonArray {
        add("updated")
        add("c")
      }
  }

  test("remove error: invalid pointer string") {
    // "notAPointer" is valid dot notation but invalid for array mutation (not a non-negative integer)
    shouldThrow<IllegalStateException> { buildJsonArray { add("a") }.mutate { remove("notAPointer") } }
  }

  test("remove error: root pointer") {
    shouldThrow<IllegalArgumentException> { buildJsonArray { add("a") }.mutate { remove("") } }
  }

  test("remove error: dash segment at leaf") {
    shouldThrow<IllegalArgumentException> { buildJsonArray { add("a") }.mutate { remove("/-") } }
  }

  test("remove error: dash segment at intermediate") {
    shouldThrow<IllegalArgumentException> {
      buildJsonArray { add(buildJsonArray { add(1) }) }.mutate { remove("/-/0") }
    }
  }

  test("remove error: non-integer segment at intermediate inside removeFromArray") {
    shouldThrow<IllegalStateException> {
      buildJsonArray { add(buildJsonArray { add("x") }) }.mutate { remove("/foo/0") }
    }
  }

  test("remove error: negative integer segment at intermediate inside removeFromArray") {
    shouldThrow<IllegalStateException> {
      buildJsonArray { add(buildJsonArray { add("x") }) }.mutate { remove("/-1/0") }
    }
  }

  test("remove error: non-integer segment") {
    shouldThrow<IllegalStateException> { buildJsonArray { add("a") }.mutate { remove("/foo") } }
  }

  test("remove error: negative integer segment") {
    shouldThrow<IllegalStateException> { buildJsonArray { add("a") }.mutate { remove("/-1") } }
  }

  test("remove error: index out of bounds at leaf") {
    shouldThrow<IndexOutOfBoundsException> { buildJsonArray { add("a") }.mutate { remove("/5") } }
  }

  test("remove error: index out of bounds via array to object intermediate") {
    shouldThrow<IndexOutOfBoundsException> {
      buildJsonArray { add(buildJsonObject { put("x", 1) }) }.mutate { remove("/5/x") }
    }
  }

  test("remove error: index out of bounds via array to array intermediate") {
    shouldThrow<IndexOutOfBoundsException> {
      buildJsonArray { add(buildJsonArray { add(1) }) }.mutate { remove("/5/0") }
    }
  }

  test("remove error: primitive at intermediate position") {
    shouldThrow<IllegalStateException> { buildJsonArray { add("a") }.mutate { remove("/0/x") } }
  }

  test("remove error: JsonNull at intermediate position") {
    shouldThrow<IllegalStateException> { buildJsonArray { add(JsonNull) }.mutate { remove("/0/x") } }
  }

  test("KPointer receiver — set String leaf") {
    val pointer = KPointer.from("/0")
    val result = buildJsonArray { add("Alice") }.mutate { pointer to "Bob" }
    result shouldBe buildJsonArray { add("Bob") }
  }

  test("KPointer receiver — set Boolean leaf") {
    val pointer = KPointer.from("/0")
    val result = buildJsonArray { add(false) }.mutate { pointer to true }
    result[0].jsonPrimitive.boolean shouldBe true
  }

  test("KPointer receiver — set Int leaf") {
    val pointer = KPointer.from("/0")
    val result = buildJsonArray { add(0) }.mutate { pointer to 42 }
    result[0].jsonPrimitive.int shouldBe 42
  }

  test("KPointer receiver — set Long leaf") {
    val pointer = KPointer.from("/0")
    val result = buildJsonArray { add(0L) }.mutate { pointer to 99L }
    result[0].jsonPrimitive.long shouldBe 99L
  }

  test("KPointer receiver — set Float leaf") {
    val pointer = KPointer.from("/0")
    val result = buildJsonArray { add(0f) }.mutate { pointer to 1.5f }
    result[0].jsonPrimitive.float shouldBe 1.5f
  }

  test("KPointer receiver — set Double leaf") {
    val pointer = KPointer.from("/0")
    val result = buildJsonArray { add(0.0) }.mutate { pointer to 3.14 }
    result[0].jsonPrimitive.double shouldBe 3.14
  }

  test("KPointer receiver — set null leaf") {
    val pointer = KPointer.from("/0")
    val result = buildJsonArray { add("old") }.mutate { pointer to null }
    result[0].jsonPrimitive.contentOrNull shouldBe null
  }

  test("KPointer receiver — set JsonElement leaf") {
    val pointer = KPointer.from("/0")
    val elem: JsonElement = JsonPrimitive("hello")
    val result = buildJsonArray { add("old") }.mutate { pointer to elem.toKpaElement() }
    result[0].jsonPrimitive.content shouldBe "hello"
  }
}
