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

private fun simpleListOf(vararg elements: KpaElement): SimpleList = SimpleList(persistentListOf(*elements))

val KpaListMutationScopeSuite by testSuite {
  test("empty lambda returns new equal instance") {
    val original = simpleListOf(SimplePrimitive("a"), SimplePrimitive("b"))

    val result = original.mutate {}

    result shouldBe original
    result shouldNotBeSameInstanceAs original
  }

  // --- String.to(X) overloads ---

  test("replace String leaf via String pointer") {
    val original = simpleListOf(SimplePrimitive("a"), SimplePrimitive("b"))

    val result = original.mutate { "/0" to "x" } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe "x"
    (result[1] as SimplePrimitive).value shouldBe "b"
  }

  test("replace Boolean leaf via String pointer") {
    val original = simpleListOf(SimplePrimitive(false))

    val result = original.mutate { "/0" to true } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe true
  }

  test("replace Int leaf via String pointer") {
    val original = simpleListOf(SimplePrimitive(0))

    val result = original.mutate { "/0" to 42 } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe 42
  }

  test("replace Long leaf via String pointer") {
    val original = simpleListOf(SimplePrimitive(0L))

    val result = original.mutate { "/0" to 99L } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe 99L
  }

  test("replace Float leaf via String pointer") {
    val original = simpleListOf(SimplePrimitive(0f))

    val result = original.mutate { "/0" to 1.5f } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe 1.5f
  }

  test("replace Double leaf via String pointer") {
    val original = simpleListOf(SimplePrimitive(0.0))

    val result = original.mutate { "/0" to 3.14 } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe 3.14
  }

  test("replace null leaf via String pointer") {
    val original = simpleListOf(SimplePrimitive("a"))

    val result = original.mutate { "/0" to null } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe null
  }

  test("replace via KpaElement variable via String pointer") {
    val original = simpleListOf(SimplePrimitive("old"))
    val elem: KpaElement = SimplePrimitive("hello")

    val result = original.mutate { "/0" to elem } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe "hello"
  }

  test("replace leaf with SimpleStruct") {
    val original = simpleListOf(SimplePrimitive("old"))
    val inner = SimpleStruct(persistentMapOf("k" to SimplePrimitive("v")))

    val result = original.mutate { "/0" to inner } as SimpleList

    result[0] shouldBe inner
  }

  test("replace leaf with SimpleList") {
    val original = simpleListOf(SimplePrimitive("old"))
    val inner = simpleListOf(SimplePrimitive(1), SimplePrimitive(2))

    val result = original.mutate { "/0" to inner } as SimpleList

    result[0] shouldBe inner
  }

  test("navigate through nested SimpleStruct at intermediate") {
    val inner = SimpleStruct(persistentMapOf("city" to SimplePrimitive("Springfield")))
    val original = simpleListOf(inner)

    val result = original.mutate { "/0/city" to "Shelbyville" } as SimpleList

    val updated = result[0] as SimpleStruct
    (updated["city"] as SimplePrimitive).value shouldBe "Shelbyville"
  }

  test("navigate through nested SimpleList at intermediate") {
    val original = simpleListOf(simpleListOf(SimplePrimitive(10), SimplePrimitive(20), SimplePrimitive(30)))

    val result = original.mutate { "/0/1" to 99 } as SimpleList

    val updated = result[0] as SimpleList
    (updated[1] as SimplePrimitive).value shouldBe 99
  }

  test("navigate through mixed nesting SimpleList to SimpleStruct to SimpleList") {
    val inner = simpleListOf(SimplePrimitive("Alpha"))
    val struct = SimpleStruct(persistentMapOf("items" to inner))
    val original = simpleListOf(struct)

    val result = original.mutate { "/0/items/0" to "Beta" } as SimpleList

    val resultStruct = result[0] as SimpleStruct
    val resultList = resultStruct["items"] as SimpleList
    (resultList[0] as SimplePrimitive).value shouldBe "Beta"
  }

  test("append via dash on non-empty list") {
    val original = simpleListOf(SimplePrimitive("a"), SimplePrimitive("b"))

    val result = original.mutate { "/-" to "c" } as SimpleList

    result.size shouldBe 3
    (result[0] as SimplePrimitive).value shouldBe "a"
    (result[1] as SimplePrimitive).value shouldBe "b"
    (result[2] as SimplePrimitive).value shouldBe "c"
  }

  test("append via dash on empty list") {
    val original = simpleListOf()

    val result = original.mutate { "/-" to "x" } as SimpleList

    result.size shouldBe 1
    (result[0] as SimplePrimitive).value shouldBe "x"
  }

  test("two consecutive dash appends") {
    val original = simpleListOf(SimplePrimitive("a"))

    val result =
      original.mutate {
        "/-" to "b"
        "/-" to "c"
      } as SimpleList

    result.size shouldBe 3
    (result[0] as SimplePrimitive).value shouldBe "a"
    (result[1] as SimplePrimitive).value shouldBe "b"
    (result[2] as SimplePrimitive).value shouldBe "c"
  }

  test("multiple mutations in single block") {
    val original = simpleListOf(SimplePrimitive("a"), SimplePrimitive("b"), SimplePrimitive("c"))

    val result =
      original.mutate {
        "/0" to "x"
        "/2" to "z"
      } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe "x"
    (result[1] as SimplePrimitive).value shouldBe "b"
    (result[2] as SimplePrimitive).value shouldBe "z"
  }

  // --- KPointer.to(X) overloads ---

  test("KPointer receiver — set String leaf") {
    val pointer = KPointer.from("/0")
    val original = simpleListOf(SimplePrimitive("a"))

    val result = original.mutate { pointer to "x" } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe "x"
  }

  test("KPointer receiver — set Boolean leaf") {
    val pointer = KPointer.from("/0")
    val original = simpleListOf(SimplePrimitive(false))

    val result = original.mutate { pointer to true } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe true
  }

  test("KPointer receiver — set Int leaf") {
    val pointer = KPointer.from("/0")
    val original = simpleListOf(SimplePrimitive(0))

    val result = original.mutate { pointer to 42 } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe 42
  }

  test("KPointer receiver — set Long leaf") {
    val pointer = KPointer.from("/0")
    val original = simpleListOf(SimplePrimitive(0L))

    val result = original.mutate { pointer to 99L } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe 99L
  }

  test("KPointer receiver — set Float leaf") {
    val pointer = KPointer.from("/0")
    val original = simpleListOf(SimplePrimitive(0f))

    val result = original.mutate { pointer to 1.5f } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe 1.5f
  }

  test("KPointer receiver — set Double leaf") {
    val pointer = KPointer.from("/0")
    val original = simpleListOf(SimplePrimitive(0.0))

    val result = original.mutate { pointer to 3.14 } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe 3.14
  }

  test("KPointer receiver — set null leaf") {
    val pointer = KPointer.from("/0")
    val original = simpleListOf(SimplePrimitive("old"))

    val result = original.mutate { pointer to null } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe null
  }

  test("KPointer receiver — set KpaElement leaf") {
    val pointer = KPointer.from("/0")
    val original = simpleListOf(SimplePrimitive("old"))
    val elem: KpaElement = SimplePrimitive("hello")

    val result = original.mutate { pointer to elem } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe "hello"
  }

  // --- remove() tests ---

  test("remove element at index 1 via String overload") {
    val original = simpleListOf(SimplePrimitive("a"), SimplePrimitive("b"), SimplePrimitive("c"))

    val result = original.mutate { remove("/1") } as SimpleList

    result.size shouldBe 2
    (result[0] as SimplePrimitive).value shouldBe "a"
    (result[1] as SimplePrimitive).value shouldBe "c"
  }

  test("remove element at index 0 via KPointer overload") {
    val original = simpleListOf(SimplePrimitive("a"), SimplePrimitive("b"), SimplePrimitive("c"))

    val result = original.mutate { remove(KPointer.from("/0")) } as SimpleList

    result.size shouldBe 2
    (result[0] as SimplePrimitive).value shouldBe "b"
    (result[1] as SimplePrimitive).value shouldBe "c"
  }

  test("remove key navigating through SimpleStruct intermediate") {
    val item = SimpleStruct(persistentMapOf("name" to SimplePrimitive("Alice"), "temp" to SimplePrimitive("delete")))
    val original = simpleListOf(item)

    val result = original.mutate { remove("/0/temp") } as SimpleList

    val updated = result[0] as SimpleStruct
    updated.keys shouldBe setOf("name")
    (updated["name"] as SimplePrimitive).value shouldBe "Alice"
  }

  test("remove element navigating through nested SimpleList") {
    val original = simpleListOf(simpleListOf(SimplePrimitive("x"), SimplePrimitive("y"), SimplePrimitive("z")))

    val result = original.mutate { remove("/0/1") } as SimpleList

    val updated = result[0] as SimpleList
    updated.size shouldBe 2
    (updated[0] as SimplePrimitive).value shouldBe "x"
    (updated[1] as SimplePrimitive).value shouldBe "z"
  }

  test("remove two elements in same mutate block") {
    val original = simpleListOf(SimplePrimitive("a"), SimplePrimitive("b"), SimplePrimitive("c"))

    val result =
      original.mutate {
        remove("/2")
        remove("/1")
      } as SimpleList

    result.size shouldBe 1
    (result[0] as SimplePrimitive).value shouldBe "a"
  }

  test("remove and set in same mutate block") {
    val original = simpleListOf(SimplePrimitive("a"), SimplePrimitive("b"), SimplePrimitive("c"))

    val result =
      original.mutate {
        remove("/1")
        "/0" to "updated"
      } as SimpleList

    result.size shouldBe 2
    (result[0] as SimplePrimitive).value shouldBe "updated"
    (result[1] as SimplePrimitive).value shouldBe "c"
  }

  // --- Error cases ---

  test("error: root pointer in to") {
    shouldThrow<IllegalArgumentException> { simpleListOf(SimplePrimitive("a")).mutate { "" to "value" } }
  }

  test("error: non-integer segment at leaf") {
    shouldThrow<IllegalStateException> { simpleListOf(SimplePrimitive("a")).mutate { "/foo" to "x" } }
  }

  test("error: negative integer at leaf") {
    shouldThrow<IllegalStateException> { simpleListOf(SimplePrimitive("a")).mutate { "/-1" to "x" } }
  }

  test("error: out-of-bounds at leaf") {
    shouldThrow<IndexOutOfBoundsException> { simpleListOf(SimplePrimitive("a")).mutate { "/5" to "x" } }
  }

  test("error: dash at intermediate position") {
    shouldThrow<IllegalArgumentException> { simpleListOf(simpleListOf(SimplePrimitive(1))).mutate { "/-/0" to 99 } }
  }

  test("error: non-integer segment at intermediate position") {
    shouldThrow<IllegalStateException> {
      val inner = SimpleStruct(persistentMapOf("x" to SimplePrimitive(1)))
      simpleListOf(inner).mutate { "/foo/x" to 2 }
    }
  }

  test("error: negative integer at intermediate position") {
    shouldThrow<IllegalStateException> {
      val inner = SimpleStruct(persistentMapOf("x" to SimplePrimitive(1)))
      simpleListOf(inner).mutate { "/-1/x" to 2 }
    }
  }

  test("error: out-of-bounds at intermediate position") {
    shouldThrow<IndexOutOfBoundsException> {
      val inner = SimpleStruct(persistentMapOf("x" to SimplePrimitive(1)))
      simpleListOf(inner).mutate { "/5/x" to 2 }
    }
  }

  test("error: intermediate node is KpaPrimitive") {
    shouldThrow<IllegalStateException> { simpleListOf(SimplePrimitive("a")).mutate { "/0/x" to "y" } }
  }

  test("error: primitive at intermediate inside nested list") {
    shouldThrow<IllegalStateException> {
      simpleListOf(simpleListOf(SimplePrimitive("primitive"))).mutate { "/0/0/x" to "y" }
    }
  }

  test("error: non-integer segment at intermediate inside applyToList") {
    shouldThrow<IllegalStateException> { simpleListOf(simpleListOf(SimplePrimitive("x"))).mutate { "/0/foo/0" to "y" } }
  }

  test("error: negative array index at intermediate inside applyToList") {
    shouldThrow<IllegalStateException> { simpleListOf(simpleListOf(SimplePrimitive("x"))).mutate { "/0/-1/0" to "y" } }
  }

  test("error: root pointer in remove") {
    shouldThrow<IllegalArgumentException> { simpleListOf(SimplePrimitive("a")).mutate { remove("") } }
  }

  test("error: dash segment at leaf in remove") {
    shouldThrow<IllegalArgumentException> { simpleListOf(SimplePrimitive("a")).mutate { remove("/-") } }
  }

  test("error: dash segment at intermediate in remove") {
    shouldThrow<IllegalArgumentException> { simpleListOf(simpleListOf(SimplePrimitive(1))).mutate { remove("/-/0") } }
  }

  test("error: non-integer segment in remove at leaf") {
    shouldThrow<IllegalStateException> { simpleListOf(SimplePrimitive("a")).mutate { remove("/foo") } }
  }

  test("error: negative integer segment in remove at leaf") {
    shouldThrow<IllegalStateException> { simpleListOf(SimplePrimitive("a")).mutate { remove("/-1") } }
  }

  test("error: index out of bounds in remove at leaf") {
    shouldThrow<IndexOutOfBoundsException> { simpleListOf(SimplePrimitive("a")).mutate { remove("/5") } }
  }

  test("error: non-integer segment at intermediate in remove") {
    shouldThrow<IllegalStateException> { simpleListOf(simpleListOf(SimplePrimitive("x"))).mutate { remove("/foo/0") } }
  }

  test("error: negative integer at intermediate in remove") {
    shouldThrow<IllegalStateException> { simpleListOf(simpleListOf(SimplePrimitive("x"))).mutate { remove("/-1/0") } }
  }

  test("error: index out of bounds via list to struct intermediate in remove") {
    shouldThrow<IndexOutOfBoundsException> {
      val inner = SimpleStruct(persistentMapOf("x" to SimplePrimitive(1)))
      simpleListOf(inner).mutate { remove("/5/x") }
    }
  }

  test("error: index out of bounds via list to list intermediate in remove") {
    shouldThrow<IndexOutOfBoundsException> { simpleListOf(simpleListOf(SimplePrimitive(1))).mutate { remove("/5/0") } }
  }

  test("error: primitive at intermediate position in remove") {
    shouldThrow<IllegalStateException> { simpleListOf(SimplePrimitive("a")).mutate { remove("/0/x") } }
  }

  test("navigate through 3-level nested lists") {
    val original = simpleListOf(simpleListOf(simpleListOf(SimplePrimitive("old"))))

    val result = original.mutate { "/0/0/0" to "new" } as SimpleList

    val level1 = result[0] as SimpleList
    val level2 = level1[0] as SimpleList
    (level2[0] as SimplePrimitive).value shouldBe "new"
  }

  test("navigate through list to struct to list") {
    val innerList = simpleListOf(SimplePrimitive(10), SimplePrimitive(20))
    val struct = SimpleStruct(persistentMapOf("items" to innerList))
    val original = simpleListOf(struct)

    val result = original.mutate { "/0/items/1" to 99 } as SimpleList

    val resultStruct = result[0] as SimpleStruct
    val resultList = resultStruct["items"] as SimpleList
    (resultList[1] as SimplePrimitive).value shouldBe 99
  }
}
