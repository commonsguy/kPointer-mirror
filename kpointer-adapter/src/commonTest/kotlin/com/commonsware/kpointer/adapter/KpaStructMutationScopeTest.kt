/*
 Copyright 2026 Mark L. Murphy

 Licensed under the Apache License, Version 2.0 (the "License");
 you may not use this file except in compliance with the License.
 You may obtain a copy of the License at

     http://www.apache.org/licenses/LICENSE-2.0

 Unless required by applicable law or agreed to in writing, software
 distributed under the License is distributed on an "AS IS" BASIS,
 WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 See the License for the specific language governing permissions and
 limitations under the License.
*/

package com.commonsware.kpointer.adapter

import com.commonsware.kpointer.KPointer
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldNotBeSameInstanceAs
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

private fun simpleStructOf(vararg entries: Pair<String, KpaElement>): SimpleStruct =
  SimpleStruct(persistentMapOf(*entries))

val KpaStructMutationScopeSuite by testSuite {
  test("empty lambda returns new equal instance") {
    val original = simpleStructOf("a" to SimplePrimitive(1), "b" to SimplePrimitive(2))

    val result = original.mutate {}

    result shouldBe original
    result shouldNotBeSameInstanceAs original
  }

  // --- String.to(X) overloads ---

  test("replace String leaf via String pointer — String value") {
    val original = simpleStructOf("name" to SimplePrimitive("Alice"))

    val result = original.mutate { "/name" to "Bob" } as SimpleStruct

    (result["name"] as SimplePrimitive).value shouldBe "Bob"
  }

  test("replace Boolean leaf via String pointer") {
    val original = simpleStructOf("flag" to SimplePrimitive(false))

    val result = original.mutate { "/flag" to true } as SimpleStruct

    (result["flag"] as SimplePrimitive).value shouldBe true
  }

  test("replace Int leaf via String pointer") {
    val original = simpleStructOf("n" to SimplePrimitive(0))

    val result = original.mutate { "/n" to 42 } as SimpleStruct

    (result["n"] as SimplePrimitive).value shouldBe 42
  }

  test("replace Long leaf via String pointer") {
    val original = simpleStructOf("n" to SimplePrimitive(0L))

    val result = original.mutate { "/n" to 99L } as SimpleStruct

    (result["n"] as SimplePrimitive).value shouldBe 99L
  }

  test("replace Float leaf via String pointer") {
    val original = simpleStructOf("n" to SimplePrimitive(0f))

    val result = original.mutate { "/n" to 1.5f } as SimpleStruct

    (result["n"] as SimplePrimitive).value shouldBe 1.5f
  }

  test("replace Double leaf via String pointer") {
    val original = simpleStructOf("n" to SimplePrimitive(0.0))

    val result = original.mutate { "/n" to 3.14 } as SimpleStruct

    (result["n"] as SimplePrimitive).value shouldBe 3.14
  }

  test("replace null leaf via String pointer") {
    val original = simpleStructOf("x" to SimplePrimitive("old"))

    val result = original.mutate { "/x" to null } as SimpleStruct

    (result["x"] as SimplePrimitive).value shouldBe null
  }

  test("replace via KpaElement variable via String pointer") {
    val original = simpleStructOf("x" to SimplePrimitive("old"))
    val elem: KpaElement = SimplePrimitive("hello")

    val result = original.mutate { "/x" to elem } as SimpleStruct

    (result["x"] as SimplePrimitive).value shouldBe "hello"
  }

  test("replace leaf with SimpleStruct") {
    val original = simpleStructOf("x" to SimplePrimitive("old"))
    val inner = simpleStructOf("k" to SimplePrimitive("v"))

    val result = original.mutate { "/x" to inner } as SimpleStruct

    result["x"] shouldBe inner
  }

  test("replace leaf with SimpleList") {
    val original = simpleStructOf("x" to SimplePrimitive("old"))
    val inner = SimpleList(persistentListOf(SimplePrimitive(1), SimplePrimitive(2)))

    val result = original.mutate { "/x" to inner } as SimpleStruct

    result["x"] shouldBe inner
  }

  test("insert new key at leaf level") {
    val original = simpleStructOf("existing" to SimplePrimitive("value"))

    val result = original.mutate { "/newKey" to "newValue" } as SimpleStruct

    (result["newKey"] as SimplePrimitive).value shouldBe "newValue"
    (result["existing"] as SimplePrimitive).value shouldBe "value"
  }

  test("navigate through nested SimpleStruct at intermediate") {
    val inner = simpleStructOf("city" to SimplePrimitive("Springfield"))
    val original = simpleStructOf("address" to inner)

    val result = original.mutate { "/address/city" to "Shelbyville" } as SimpleStruct

    val updated = result["address"] as SimpleStruct
    (updated["city"] as SimplePrimitive).value shouldBe "Shelbyville"
  }

  test("navigate through nested SimpleList at intermediate") {
    val original =
      simpleStructOf(
        "scores" to SimpleList(persistentListOf(SimplePrimitive(10), SimplePrimitive(20), SimplePrimitive(30)))
      )

    val result = original.mutate { "/scores/1" to 99 } as SimpleStruct

    val updated = result["scores"] as SimpleList
    (updated[1] as SimplePrimitive).value shouldBe 99
  }

  test("navigate through mixed nesting SimpleStruct to SimpleList to SimpleStruct") {
    val inner = simpleStructOf("name" to SimplePrimitive("Alpha"))
    val list = SimpleList(persistentListOf(inner))
    val original = simpleStructOf("items" to list)

    val result = original.mutate { "/items/0/name" to "Beta" } as SimpleStruct

    val items = result["items"] as SimpleList
    val item = items[0] as SimpleStruct
    (item["name"] as SimplePrimitive).value shouldBe "Beta"
  }

  test("multiple mutations in single block") {
    val original = simpleStructOf("a" to SimplePrimitive(1), "b" to SimplePrimitive(2), "c" to SimplePrimitive(3))

    val result =
      original.mutate {
        "/a" to 10
        "/c" to 30
      } as SimpleStruct

    (result["a"] as SimplePrimitive).value shouldBe 10
    (result["b"] as SimplePrimitive).value shouldBe 2
    (result["c"] as SimplePrimitive).value shouldBe 30
  }

  // --- KPointer.to(X) overloads ---

  test("KPointer receiver — set String leaf") {
    val pointer = KPointer.from("/name")
    val original = simpleStructOf("name" to SimplePrimitive("Alice"))

    val result = original.mutate { pointer to "Bob" } as SimpleStruct

    (result["name"] as SimplePrimitive).value shouldBe "Bob"
  }

  test("KPointer receiver — set Boolean leaf") {
    val pointer = KPointer.from("/flag")
    val original = simpleStructOf("flag" to SimplePrimitive(false))

    val result = original.mutate { pointer to true } as SimpleStruct

    (result["flag"] as SimplePrimitive).value shouldBe true
  }

  test("KPointer receiver — set Int leaf") {
    val pointer = KPointer.from("/n")
    val original = simpleStructOf("n" to SimplePrimitive(0))

    val result = original.mutate { pointer to 42 } as SimpleStruct

    (result["n"] as SimplePrimitive).value shouldBe 42
  }

  test("KPointer receiver — set Long leaf") {
    val pointer = KPointer.from("/n")
    val original = simpleStructOf("n" to SimplePrimitive(0L))

    val result = original.mutate { pointer to 99L } as SimpleStruct

    (result["n"] as SimplePrimitive).value shouldBe 99L
  }

  test("KPointer receiver — set Float leaf") {
    val pointer = KPointer.from("/n")
    val original = simpleStructOf("n" to SimplePrimitive(0f))

    val result = original.mutate { pointer to 1.5f } as SimpleStruct

    (result["n"] as SimplePrimitive).value shouldBe 1.5f
  }

  test("KPointer receiver — set Double leaf") {
    val pointer = KPointer.from("/n")
    val original = simpleStructOf("n" to SimplePrimitive(0.0))

    val result = original.mutate { pointer to 3.14 } as SimpleStruct

    (result["n"] as SimplePrimitive).value shouldBe 3.14
  }

  test("KPointer receiver — set null leaf") {
    val pointer = KPointer.from("/x")
    val original = simpleStructOf("x" to SimplePrimitive("old"))

    val result = original.mutate { pointer to null } as SimpleStruct

    (result["x"] as SimplePrimitive).value shouldBe null
  }

  test("KPointer receiver — set KpaElement leaf") {
    val pointer = KPointer.from("/x")
    val original = simpleStructOf("x" to SimplePrimitive("old"))
    val elem: KpaElement = SimplePrimitive("hello")

    val result = original.mutate { pointer to elem } as SimpleStruct

    (result["x"] as SimplePrimitive).value shouldBe "hello"
  }

  // --- remove() tests ---

  test("remove existing key at depth 1 via String overload") {
    val original = simpleStructOf("a" to SimplePrimitive("keep"), "b" to SimplePrimitive("remove"))

    val result = original.mutate { remove("/b") } as SimpleStruct

    result.keys shouldBe setOf("a")
    (result["a"] as SimplePrimitive).value shouldBe "keep"
  }

  test("remove existing key at depth 1 via KPointer overload") {
    val original = simpleStructOf("a" to SimplePrimitive("keep"), "b" to SimplePrimitive("remove"))

    val result = original.mutate { remove(KPointer.from("/b")) } as SimpleStruct

    result.keys shouldBe setOf("a")
    (result["a"] as SimplePrimitive).value shouldBe "keep"
  }

  test("remove key nested inside SimpleStruct") {
    val inner = simpleStructOf("city" to SimplePrimitive("Springfield"), "zip" to SimplePrimitive("12345"))
    val original = simpleStructOf("address" to inner)

    val result = original.mutate { remove("/address/city") } as SimpleStruct

    val updated = result["address"] as SimpleStruct
    updated.keys shouldBe setOf("zip")
    (updated["zip"] as SimplePrimitive).value shouldBe "12345"
  }

  test("remove key navigating through SimpleList intermediate") {
    val item = simpleStructOf("name" to SimplePrimitive("Alice"), "temp" to SimplePrimitive("delete"))
    val list = SimpleList(persistentListOf(item))
    val original = simpleStructOf("items" to list)

    val result = original.mutate { remove("/items/0/temp") } as SimpleStruct

    val items = result["items"] as SimpleList
    val updated = items[0] as SimpleStruct
    updated.keys shouldBe setOf("name")
    (updated["name"] as SimplePrimitive).value shouldBe "Alice"
  }

  test("remove key whose value is a SimpleStruct") {
    val inner = simpleStructOf("x" to SimplePrimitive(1))
    val original = simpleStructOf("a" to SimplePrimitive("keep"), "nested" to inner)

    val result = original.mutate { remove("/nested") } as SimpleStruct

    result.keys shouldBe setOf("a")
    (result["a"] as SimplePrimitive).value shouldBe "keep"
  }

  test("remove key whose value is a SimpleList") {
    val list = SimpleList(persistentListOf(SimplePrimitive(1), SimplePrimitive(2)))
    val original = simpleStructOf("a" to SimplePrimitive("keep"), "items" to list)

    val result = original.mutate { remove("/items") } as SimpleStruct

    result.keys shouldBe setOf("a")
    (result["a"] as SimplePrimitive).value shouldBe "keep"
  }

  test("remove two keys in same mutate block") {
    val original =
      simpleStructOf(
        "a" to SimplePrimitive("keep"),
        "b" to SimplePrimitive("remove1"),
        "c" to SimplePrimitive("remove2"),
      )

    val result =
      original.mutate {
        remove("/b")
        remove("/c")
      } as SimpleStruct

    result.keys shouldBe setOf("a")
    (result["a"] as SimplePrimitive).value shouldBe "keep"
  }

  test("remove and set in same mutate block") {
    val original = simpleStructOf("a" to SimplePrimitive("keep"), "b" to SimplePrimitive("remove"))

    val result =
      original.mutate {
        remove("/b")
        "/a" to "updated"
      } as SimpleStruct

    result.keys shouldBe setOf("a")
    (result["a"] as SimplePrimitive).value shouldBe "updated"
  }

  // --- Error cases ---

  test("error: root pointer in to") {
    shouldThrow<IllegalArgumentException> { simpleStructOf("x" to SimplePrimitive(1)).mutate { "" to "value" } }
  }

  test("error: absent key at intermediate position in to") {
    shouldThrow<IllegalStateException> { simpleStructOf("x" to SimplePrimitive(1)).mutate { "/missing/key" to "y" } }
  }

  test("error: intermediate node is KpaPrimitive in to") {
    shouldThrow<IllegalStateException> { simpleStructOf("x" to SimplePrimitive("a")).mutate { "/x/y" to "b" } }
  }

  test("error: root pointer in remove") {
    shouldThrow<IllegalArgumentException> { simpleStructOf("x" to SimplePrimitive(1)).mutate { remove("") } }
  }

  test("error: key not found at leaf depth 1 in remove") {
    shouldThrow<IllegalArgumentException> { simpleStructOf("a" to SimplePrimitive(1)).mutate { remove("/missing") } }
  }

  test("error: key not found at leaf depth 2+ in remove") {
    shouldThrow<IllegalArgumentException> {
      val inner = simpleStructOf("b" to SimplePrimitive(1))
      simpleStructOf("a" to inner).mutate { remove("/a/missing") }
    }
  }

  test("error: absent key at intermediate position in remove") {
    shouldThrow<IllegalStateException> { simpleStructOf("x" to SimplePrimitive(1)).mutate { remove("/missing/key") } }
  }

  test("error: primitive at intermediate position in remove") {
    shouldThrow<IllegalStateException> { simpleStructOf("x" to SimplePrimitive("a")).mutate { remove("/x/y") } }
  }

  test("navigate through 3-level nested SimpleStructs") {
    val deepInner = simpleStructOf("c" to SimplePrimitive("old"))
    val middle = simpleStructOf("b" to deepInner)
    val original = simpleStructOf("a" to middle)

    val result = original.mutate { "/a/b/c" to "new" } as SimpleStruct

    val a = result["a"] as SimpleStruct
    val b = a["b"] as SimpleStruct
    (b["c"] as SimplePrimitive).value shouldBe "new"
  }

  test("navigate from nested SimpleStruct through SimpleList") {
    val list = SimpleList(persistentListOf(SimplePrimitive(10), SimplePrimitive(20)))
    val inner = simpleStructOf("b" to list)
    val original = simpleStructOf("a" to inner)

    val result = original.mutate { "/a/b/1" to 99 } as SimpleStruct

    val a = result["a"] as SimpleStruct
    val b = a["b"] as SimpleList
    (b[1] as SimplePrimitive).value shouldBe 99
  }

  test("error: non-navigable node inside nested SimpleStruct") {
    shouldThrow<IllegalStateException> {
      val inner = simpleStructOf("b" to SimplePrimitive("primitive"))
      simpleStructOf("a" to inner).mutate { "/a/b/c" to "x" }
    }
  }

  test("error: absent key inside nested SimpleStruct") {
    shouldThrow<IllegalStateException> {
      val inner = simpleStructOf()
      simpleStructOf("a" to inner).mutate { "/a/b/c" to "x" }
    }
  }
}
