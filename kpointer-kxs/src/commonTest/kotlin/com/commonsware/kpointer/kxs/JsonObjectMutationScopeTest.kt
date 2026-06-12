package com.commonsware.kpointer.kxs

import com.commonsware.kpointer.KPointer
import com.commonsware.kpointer.adapter.mutate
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
import kotlinx.serialization.json.putJsonObject

val JsonObjectMutationScopeSuite by testSuite {
  test("empty lambda returns new equal instance") {
    val original = buildJsonObject {
      put("a", 1)
      put("b", 2)
    }
    val result = (original.asKpaStruct().mutate {} as JsonObjectAdapter).backing
    result shouldBe original
    result shouldNotBeSameInstanceAs original
  }

  test("replace String leaf") {
    val result =
      (buildJsonObject { put("name", "Alice") }.asKpaStruct().mutate { "/name" to "Bob" } as JsonObjectAdapter).backing
    result shouldBe buildJsonObject { put("name", "Bob") }
  }

  test("replace Boolean leaf") {
    val result =
      (buildJsonObject { put("flag", false) }.asKpaStruct().mutate { "/flag" to true } as JsonObjectAdapter).backing
    result["flag"]?.jsonPrimitive?.boolean shouldBe true
  }

  test("replace Int leaf") {
    val result = (buildJsonObject { put("n", 0) }.asKpaStruct().mutate { "/n" to 42 } as JsonObjectAdapter).backing
    result["n"]?.jsonPrimitive?.int shouldBe 42
  }

  test("replace Long leaf") {
    val result = (buildJsonObject { put("n", 0L) }.asKpaStruct().mutate { "/n" to 99L } as JsonObjectAdapter).backing
    result["n"]?.jsonPrimitive?.long shouldBe 99L
  }

  test("replace Float leaf") {
    val result = (buildJsonObject { put("n", 0f) }.asKpaStruct().mutate { "/n" to 1.5f } as JsonObjectAdapter).backing
    result["n"]?.jsonPrimitive?.float shouldBe 1.5f
  }

  test("replace Double leaf") {
    val result = (buildJsonObject { put("n", 0.0) }.asKpaStruct().mutate { "/n" to 3.14 } as JsonObjectAdapter).backing
    result["n"]?.jsonPrimitive?.double shouldBe 3.14
  }

  test("replace null leaf") {
    val result =
      (buildJsonObject { put("x", "old") }.asKpaStruct().mutate { "/x" to null } as JsonObjectAdapter).backing
    result["x"]?.jsonPrimitive?.contentOrNull shouldBe null
  }

  test("replace via JsonElement variable") {
    val elem: JsonElement = JsonPrimitive("hello")
    val result =
      (buildJsonObject { put("x", "old") }.asKpaStruct().mutate { "/x" to elem.toKpaElement() } as JsonObjectAdapter)
        .backing
    result["x"]?.jsonPrimitive?.content shouldBe "hello"
  }

  test("replace via JsonNull typed as JsonElement") {
    val elem: JsonElement = JsonNull
    val result =
      (buildJsonObject { put("x", "old") }.asKpaStruct().mutate { "/x" to elem.toKpaElement() } as JsonObjectAdapter)
        .backing
    result["x"]!!.jsonPrimitive.contentOrNull shouldBe null
  }

  test("replace leaf with JsonObject") {
    val inner = buildJsonObject { put("k", "v") }
    val result =
      (buildJsonObject { put("x", "old") }.asKpaStruct().mutate { "/x" to inner.toKpaElement() } as JsonObjectAdapter)
        .backing
    result["x"]?.jsonObject shouldBe inner
  }

  test("replace leaf with JsonArray") {
    val inner = buildJsonArray {
      add(1)
      add(2)
    }
    val result =
      (buildJsonObject { put("x", "old") }.asKpaStruct().mutate { "/x" to inner.toKpaElement() } as JsonObjectAdapter)
        .backing
    result["x"]?.jsonArray shouldBe inner
  }

  test("insert new key at leaf level") {
    val result =
      (buildJsonObject { put("existing", "value") }.asKpaStruct().mutate { "/newKey" to "newValue" }
          as JsonObjectAdapter)
        .backing
    result["newKey"]?.jsonPrimitive?.content shouldBe "newValue"
    result["existing"]?.jsonPrimitive?.content shouldBe "value"
  }

  test("navigate through nested JsonObject at intermediate") {
    val result =
      (buildJsonObject { putJsonObject("address") { put("city", "Springfield") } }
          .asKpaStruct()
          .mutate { "/address/city" to "Shelbyville" } as JsonObjectAdapter)
        .backing
    result["address"]?.jsonObject["city"]?.jsonPrimitive?.content shouldBe "Shelbyville"
  }

  test("navigate through nested JsonArray at intermediate") {
    val result =
      (buildJsonObject {
            putJsonArray("scores") {
              add(10)
              add(20)
              add(30)
            }
          }
          .asKpaStruct()
          .mutate { "/scores/1" to 99 } as JsonObjectAdapter)
        .backing
    result["scores"]?.jsonArray[1]?.jsonPrimitive?.int shouldBe 99
  }

  test("navigate through mixed nesting object to array to object") {
    val result =
      (buildJsonObject { putJsonArray("items") { add(buildJsonObject { put("name", "Alpha") }) } }
          .asKpaStruct()
          .mutate { "/items/0/name" to "Beta" } as JsonObjectAdapter)
        .backing
    result["items"]?.jsonArray[0]?.jsonObject["name"]?.jsonPrimitive?.content shouldBe "Beta"
  }

  test("dash at intermediate position in nested array") {
    shouldThrow<IllegalArgumentException> {
      buildJsonObject { putJsonArray("arr") { add(buildJsonArray { add(1) }) } }
        .asKpaStruct()
        .mutate { "/arr/-/0" to 99 }
    }
  }

  test("out-of-bounds array index when array is nested inside object") {
    shouldThrow<IndexOutOfBoundsException> {
      buildJsonObject { putJsonArray("scores") { add(10) } }.asKpaStruct().mutate { "/scores/5" to 99 }
    }
  }

  test("multiple mutations in single block") {
    val result =
      (buildJsonObject {
            put("a", 1)
            put("b", 2)
            put("c", 3)
          }
          .asKpaStruct()
          .mutate {
            "/a" to 10
            "/c" to 30
          } as JsonObjectAdapter)
        .backing
    result shouldBe
      buildJsonObject {
        put("a", 10)
        put("b", 2)
        put("c", 30)
      }
  }

  test("dispatcher accepts dot-notation pointer as valid") {
    // "notAPointer" is valid dot notation representing a single segment
    val result =
      (buildJsonObject { put("x", 1) }.asKpaStruct().mutate { "notAPointer" to "value" } as JsonObjectAdapter).backing
    result shouldBe
      buildJsonObject {
        put("x", 1)
        put("notAPointer", "value")
      }
  }

  test("error: root pointer") {
    shouldThrow<IllegalArgumentException> { buildJsonObject { put("x", 1) }.asKpaStruct().mutate { "" to "x" } }
  }

  test("error: absent key at intermediate position") {
    shouldThrow<IllegalStateException> {
      buildJsonObject { put("x", 1) }.asKpaStruct().mutate { "/missing/key" to "y" }
    }
  }

  test("error: intermediate node is JsonPrimitive") {
    shouldThrow<IllegalStateException> { buildJsonObject { put("x", "a") }.asKpaStruct().mutate { "/x/y" to "b" } }
  }

  test("error: intermediate node is JsonNull") {
    shouldThrow<IllegalStateException> {
      buildJsonObject { put("x", null as String?) }.asKpaStruct().mutate { "/x/y" to "b" }
    }
  }

  test("error: negative array index when array is nested inside object") {
    shouldThrow<IllegalStateException> {
      buildJsonObject { putJsonArray("scores") { add(10) } }.asKpaStruct().mutate { "/scores/-1" to 99 }
    }
  }

  test("navigate through 3-level nested objects") {
    val result =
      (buildJsonObject { putJsonObject("a") { putJsonObject("b") { put("c", "old") } } }
          .asKpaStruct()
          .mutate { "/a/b/c" to "new" } as JsonObjectAdapter)
        .backing
    result["a"]?.jsonObject["b"]?.jsonObject["c"]?.jsonPrimitive?.content shouldBe "new"
  }

  test("navigate from nested object through array") {
    val result =
      (buildJsonObject {
            putJsonObject("a") {
              putJsonArray("b") {
                add(10)
                add(20)
              }
            }
          }
          .asKpaStruct()
          .mutate { "/a/b/1" to 99 } as JsonObjectAdapter)
        .backing
    result["a"]?.jsonObject["b"]?.jsonArray[1]?.jsonPrimitive?.int shouldBe 99
  }

  test("error: non-navigable node inside nested object") {
    shouldThrow<IllegalStateException> {
      buildJsonObject { putJsonObject("a") { put("b", "primitive") } }.asKpaStruct().mutate { "/a/b/c" to "x" }
    }
  }

  test("error: absent key inside nested object") {
    shouldThrow<IllegalStateException> {
      buildJsonObject { putJsonObject("a") {} }.asKpaStruct().mutate { "/a/b/c" to "x" }
    }
  }

  // --- remove() tests ---

  test("remove existing key at depth 1 via String overload") {
    val result =
      (buildJsonObject {
            put("a", "keep")
            put("b", "remove")
          }
          .asKpaStruct()
          .mutate { remove("/b") } as JsonObjectAdapter)
        .backing
    result shouldBe buildJsonObject { put("a", "keep") }
  }

  test("remove existing key at depth 1 via KPointer overload") {
    val result =
      (buildJsonObject {
            put("a", "keep")
            put("b", "remove")
          }
          .asKpaStruct()
          .mutate { remove(KPointer.from("/b")) } as JsonObjectAdapter)
        .backing
    result shouldBe buildJsonObject { put("a", "keep") }
  }

  test("remove key nested inside JsonObject") {
    val result =
      (buildJsonObject {
            putJsonObject("address") {
              put("city", "Springfield")
              put("zip", "12345")
            }
          }
          .asKpaStruct()
          .mutate { remove("/address/city") } as JsonObjectAdapter)
        .backing
    result shouldBe buildJsonObject { putJsonObject("address") { put("zip", "12345") } }
  }

  test("remove key navigating through JsonArray intermediate") {
    val result =
      (buildJsonObject {
            putJsonArray("items") {
              add(
                buildJsonObject {
                  put("name", "Alice")
                  put("temp", "delete")
                }
              )
            }
          }
          .asKpaStruct()
          .mutate { remove("/items/0/temp") } as JsonObjectAdapter)
        .backing
    result shouldBe buildJsonObject { putJsonArray("items") { add(buildJsonObject { put("name", "Alice") }) } }
  }

  test("remove key whose value is a JsonObject") {
    val result =
      (buildJsonObject {
            put("a", "keep")
            putJsonObject("nested") { put("x", 1) }
          }
          .asKpaStruct()
          .mutate { remove("/nested") } as JsonObjectAdapter)
        .backing
    result shouldBe buildJsonObject { put("a", "keep") }
  }

  test("remove key whose value is a JsonArray") {
    val result =
      (buildJsonObject {
            put("a", "keep")
            putJsonArray("items") {
              add(1)
              add(2)
            }
          }
          .asKpaStruct()
          .mutate { remove("/items") } as JsonObjectAdapter)
        .backing
    result shouldBe buildJsonObject { put("a", "keep") }
  }

  test("remove two keys in same mutate block") {
    val result =
      (buildJsonObject {
            put("a", "keep")
            put("b", "remove1")
            put("c", "remove2")
          }
          .asKpaStruct()
          .mutate {
            remove("/b")
            remove("/c")
          } as JsonObjectAdapter)
        .backing
    result shouldBe buildJsonObject { put("a", "keep") }
  }

  test("remove and set in same mutate block") {
    val result =
      (buildJsonObject {
            put("a", "keep")
            put("b", "remove")
          }
          .asKpaStruct()
          .mutate {
            remove("/b")
            "/a" to "updated"
          } as JsonObjectAdapter)
        .backing
    result shouldBe buildJsonObject { put("a", "updated") }
  }

  test("remove error: invalid pointer string") {
    shouldThrow<IllegalArgumentException> {
      buildJsonObject { put("x", 1) }.asKpaStruct().mutate { remove("notAPointer") }
    }
  }

  test("remove error: root pointer") {
    shouldThrow<IllegalArgumentException> { buildJsonObject { put("x", 1) }.asKpaStruct().mutate { remove("") } }
  }

  test("remove error: key not found at leaf depth 1") {
    shouldThrow<IllegalArgumentException> {
      buildJsonObject { put("a", 1) }.asKpaStruct().mutate { remove("/missing") }
    }
  }

  test("remove error: key not found at leaf depth 2+") {
    shouldThrow<IllegalArgumentException> {
      buildJsonObject { putJsonObject("a") { put("b", 1) } }.asKpaStruct().mutate { remove("/a/missing") }
    }
  }

  test("remove error: absent key at intermediate position") {
    shouldThrow<IllegalStateException> {
      buildJsonObject { put("x", 1) }.asKpaStruct().mutate { remove("/missing/key") }
    }
  }

  test("remove error: primitive at intermediate position") {
    shouldThrow<IllegalStateException> { buildJsonObject { put("x", "a") }.asKpaStruct().mutate { remove("/x/y") } }
  }

  test("remove error: JsonNull at intermediate position") {
    shouldThrow<IllegalStateException> {
      buildJsonObject { put("x", null as String?) }.asKpaStruct().mutate { remove("/x/y") }
    }
  }

  test("remove error: index out of bounds via nested JsonArray intermediate") {
    shouldThrow<IndexOutOfBoundsException> {
      buildJsonObject { putJsonArray("scores") { add(10) } }.asKpaStruct().mutate { remove("/scores/5") }
    }
  }

  test("KPointer receiver — set String leaf") {
    val pointer = KPointer.from("/name")
    val result =
      (buildJsonObject { put("name", "Alice") }.asKpaStruct().mutate { pointer to "Bob" } as JsonObjectAdapter).backing
    result shouldBe buildJsonObject { put("name", "Bob") }
  }

  test("KPointer receiver — set Boolean leaf") {
    val pointer = KPointer.from("/flag")
    val result =
      (buildJsonObject { put("flag", false) }.asKpaStruct().mutate { pointer to true } as JsonObjectAdapter).backing
    result["flag"]?.jsonPrimitive?.boolean shouldBe true
  }

  test("KPointer receiver — set Int leaf") {
    val pointer = KPointer.from("/n")
    val result = (buildJsonObject { put("n", 0) }.asKpaStruct().mutate { pointer to 42 } as JsonObjectAdapter).backing
    result["n"]?.jsonPrimitive?.int shouldBe 42
  }

  test("KPointer receiver — set Long leaf") {
    val pointer = KPointer.from("/n")
    val result = (buildJsonObject { put("n", 0L) }.asKpaStruct().mutate { pointer to 99L } as JsonObjectAdapter).backing
    result["n"]?.jsonPrimitive?.long shouldBe 99L
  }

  test("KPointer receiver — set Float leaf") {
    val pointer = KPointer.from("/n")
    val result =
      (buildJsonObject { put("n", 0f) }.asKpaStruct().mutate { pointer to 1.5f } as JsonObjectAdapter).backing
    result["n"]?.jsonPrimitive?.float shouldBe 1.5f
  }

  test("KPointer receiver — set Double leaf") {
    val pointer = KPointer.from("/n")
    val result =
      (buildJsonObject { put("n", 0.0) }.asKpaStruct().mutate { pointer to 3.14 } as JsonObjectAdapter).backing
    result["n"]?.jsonPrimitive?.double shouldBe 3.14
  }

  test("KPointer receiver — set null leaf") {
    val pointer = KPointer.from("/x")
    val result =
      (buildJsonObject { put("x", "old") }.asKpaStruct().mutate { pointer to null } as JsonObjectAdapter).backing
    result["x"]?.jsonPrimitive?.contentOrNull shouldBe null
  }

  test("KPointer receiver — set JsonElement leaf") {
    val pointer = KPointer.from("/x")
    val elem: JsonElement = JsonPrimitive("hello")
    val result =
      (buildJsonObject { put("x", "old") }.asKpaStruct().mutate { pointer to elem.toKpaElement() } as JsonObjectAdapter)
        .backing
    result["x"]?.jsonPrimitive?.content shouldBe "hello"
  }
}
