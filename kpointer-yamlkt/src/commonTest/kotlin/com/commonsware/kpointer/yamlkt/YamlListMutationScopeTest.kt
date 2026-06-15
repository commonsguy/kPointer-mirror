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

package com.commonsware.kpointer.yamlkt

import com.commonsware.kpointer.KPointer
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldNotBeSameInstanceAs
import net.mamoe.yamlkt.YamlElement
import net.mamoe.yamlkt.YamlList
import net.mamoe.yamlkt.YamlLiteral
import net.mamoe.yamlkt.YamlMap
import net.mamoe.yamlkt.YamlNull

private fun yamlMap(vararg pairs: Pair<String, YamlElement>): YamlMap {
  val entries = LinkedHashMap<YamlElement, YamlElement>(pairs.size)

  for ((k, v) in pairs) {
    entries[YamlLiteral(k)] = v
  }

  return YamlMap(entries)
}

private fun yamlList(vararg values: YamlElement): YamlList = YamlList(values.toList())

val YamlListMutationScopeSuite by testSuite {
  test("empty lambda returns new equal instance") {
    val original = yamlList(YamlLiteral("a"), YamlLiteral("b"))
    val result = original.mutate {}
    result shouldBe original
    result shouldNotBeSameInstanceAs original
  }

  test("replace String leaf") {
    val result = yamlList(YamlLiteral("a"), YamlLiteral("b")).mutate { "/0" to "x" }
    result shouldBe yamlList(YamlLiteral("x"), YamlLiteral("b"))
  }

  test("replace Boolean leaf") {
    val result = yamlList(YamlLiteral("false")).mutate { "/0" to true }
    (result[0] as YamlLiteral).content shouldBe "true"
  }

  test("replace Int leaf") {
    val result = yamlList(YamlLiteral("0")).mutate { "/0" to 42 }
    (result[0] as YamlLiteral).content shouldBe "42"
  }

  test("replace Long leaf") {
    val result = yamlList(YamlLiteral("0")).mutate { "/0" to 99L }
    (result[0] as YamlLiteral).content shouldBe "99"
  }

  test("replace Float leaf") {
    val result = yamlList(YamlLiteral("0")).mutate { "/0" to 1.5f }
    (result[0] as YamlLiteral).content shouldBe "1.5"
  }

  test("replace Double leaf") {
    val result = yamlList(YamlLiteral("0")).mutate { "/0" to 3.14 }
    (result[0] as YamlLiteral).content shouldBe "3.14"
  }

  test("replace null leaf") {
    val result = yamlList(YamlLiteral("a")).mutate { "/0" to null }
    result[0] shouldBe YamlNull
  }

  test("replace via YamlElement variable") {
    val elem: YamlElement = YamlLiteral("hello")
    val result = yamlList(YamlLiteral("a")).mutate { "/0" to elem.toKpaElement() }
    (result[0] as YamlLiteral).content shouldBe "hello"
  }

  test("replace via YamlNull typed as YamlElement") {
    val elem: YamlElement = YamlNull
    val result = yamlList(YamlLiteral("a")).mutate { "/0" to elem.toKpaElement() }
    result[0] shouldBe YamlNull
  }

  test("replace leaf with YamlMap") {
    val obj = yamlMap("k" to YamlLiteral("v"))
    val result = yamlList(YamlLiteral("placeholder")).mutate { "/0" to obj.toKpaElement() }
    result[0] shouldBe obj
  }

  test("replace leaf with YamlList") {
    val inner = yamlList(YamlLiteral("1"), YamlLiteral("2"))
    val result = yamlList(YamlLiteral("placeholder")).mutate { "/0" to inner.toKpaElement() }
    result[0] shouldBe inner
  }

  test("navigate through nested YamlMap at intermediate") {
    val result = yamlList(yamlMap("name" to YamlLiteral("Alice"))).mutate { "/0/name" to "Bob" }
    val first = result[0] as YamlMap
    (first[YamlLiteral("name")] as YamlLiteral).content shouldBe "Bob"
  }

  test("navigate through nested YamlList at intermediate") {
    val result = yamlList(yamlList(YamlLiteral("10"), YamlLiteral("20"))).mutate { "/0/1" to 99 }
    val first = result[0] as YamlList
    (first[1] as YamlLiteral).content shouldBe "99"
  }

  test("navigate through mixed nesting list to map to list") {
    val result =
      yamlList(yamlMap("scores" to yamlList(YamlLiteral("1"), YamlLiteral("2"), YamlLiteral("3")))).mutate {
        "/0/scores/2" to 100
      }
    val first = result[0] as YamlMap
    val scores = first[YamlLiteral("scores")] as YamlList
    (scores[2] as YamlLiteral).content shouldBe "100"
  }

  test("append via dash on non-empty list") {
    val result = yamlList(YamlLiteral("a"), YamlLiteral("b")).mutate { "/-" to "c" }
    result shouldBe yamlList(YamlLiteral("a"), YamlLiteral("b"), YamlLiteral("c"))
  }

  test("append via dash on empty list") {
    val result = yamlList().mutate { "/-" to "x" }
    result shouldBe yamlList(YamlLiteral("x"))
  }

  test("two consecutive dash appends") {
    val result =
      yamlList(YamlLiteral("a")).mutate {
        "/-" to "b"
        "/-" to "c"
      }
    result shouldBe yamlList(YamlLiteral("a"), YamlLiteral("b"), YamlLiteral("c"))
  }

  test("multiple mutations in single block") {
    val result =
      yamlList(YamlLiteral("a"), YamlLiteral("b"), YamlLiteral("c")).mutate {
        "/0" to "x"
        "/2" to "z"
      }
    result shouldBe yamlList(YamlLiteral("x"), YamlLiteral("b"), YamlLiteral("z"))
  }

  test("error: invalid pointer string") {
    shouldThrow<IllegalStateException> { yamlList(YamlLiteral("a")).mutate { "notAPointer" to "x" } }
  }

  test("error: root pointer") {
    shouldThrow<IllegalArgumentException> { yamlList(YamlLiteral("a")).mutate { "" to "x" } }
  }

  test("error: dash at non-leaf intermediate position") {
    shouldThrow<IllegalArgumentException> { yamlList(yamlList(YamlLiteral("1"))).mutate { "/-/0" to 99 } }
  }

  test("error: non-integer non-dash segment at leaf") {
    shouldThrow<IllegalStateException> { yamlList(YamlLiteral("a")).mutate { "/foo" to "x" } }
  }

  test("error: non-integer segment at intermediate position") {
    shouldThrow<IllegalStateException> { yamlList(yamlMap("x" to YamlLiteral("1"))).mutate { "/foo/x" to 2 } }
  }

  test("error: negative integer at leaf") {
    shouldThrow<IllegalStateException> { yamlList(YamlLiteral("a")).mutate { "/-1" to "x" } }
  }

  test("error: out-of-bounds at leaf") {
    shouldThrow<IndexOutOfBoundsException> { yamlList(YamlLiteral("a")).mutate { "/5" to "x" } }
  }

  test("error: out-of-bounds at intermediate position") {
    shouldThrow<IndexOutOfBoundsException> { yamlList(yamlMap("x" to YamlLiteral("1"))).mutate { "/5/x" to 2 } }
  }

  test("error: intermediate node is YamlPrimitive") {
    shouldThrow<IllegalStateException> { yamlList(YamlLiteral("a")).mutate { "/0/x" to "y" } }
  }

  test("error: intermediate node is YamlNull") {
    shouldThrow<IllegalStateException> { yamlList(YamlNull).mutate { "/0/x" to "y" } }
  }

  test("navigate through nested list then map") {
    val result = yamlList(yamlList(yamlMap("name" to YamlLiteral("old")))).mutate { "/0/0/name" to "new" }
    val a = result[0] as YamlList
    val b = a[0] as YamlMap
    (b[YamlLiteral("name")] as YamlLiteral).content shouldBe "new"
  }

  test("navigate through 3-level nested lists") {
    val result = yamlList(yamlList(yamlList(YamlLiteral("old")))).mutate { "/0/0/0" to "new" }
    val a = result[0] as YamlList
    val b = a[0] as YamlList
    (b[0] as YamlLiteral).content shouldBe "new"
  }

  test("error: primitive at intermediate inside nested list") {
    shouldThrow<IllegalStateException> { yamlList(yamlList(YamlLiteral("primitive"))).mutate { "/0/0/x" to "y" } }
  }

  test("error: non-integer segment at intermediate inside applyToList") {
    shouldThrow<IllegalStateException> { yamlList(yamlList(YamlLiteral("x"))).mutate { "/0/foo/0" to "y" } }
  }

  test("error: negative integer at intermediate position") {
    shouldThrow<IllegalStateException> { yamlList(yamlMap("x" to YamlLiteral("1"))).mutate { "/-1/x" to 2 } }
  }

  test("error: negative list index at intermediate inside applyToList") {
    shouldThrow<IllegalStateException> { yamlList(yamlList(YamlLiteral("x"))).mutate { "/0/-1/0" to "y" } }
  }

  // --- remove() tests ---

  test("remove element at depth 1 via String overload") {
    val result = yamlList(YamlLiteral("a"), YamlLiteral("b"), YamlLiteral("c")).mutate { remove("/1") }
    result shouldBe yamlList(YamlLiteral("a"), YamlLiteral("c"))
  }

  test("remove element at depth 1 via KPointer overload") {
    val result = yamlList(YamlLiteral("a"), YamlLiteral("b"), YamlLiteral("c")).mutate { remove(KPointer.from("/0")) }
    result shouldBe yamlList(YamlLiteral("b"), YamlLiteral("c"))
  }

  test("remove key navigating through YamlMap intermediate") {
    val result =
      yamlList(yamlMap("name" to YamlLiteral("Alice"), "temp" to YamlLiteral("delete"))).mutate { remove("/0/temp") }
    result shouldBe yamlList(yamlMap("name" to YamlLiteral("Alice")))
  }

  test("remove element navigating through nested YamlList") {
    val result = yamlList(yamlList(YamlLiteral("x"), YamlLiteral("y"), YamlLiteral("z"))).mutate { remove("/0/1") }
    result shouldBe yamlList(yamlList(YamlLiteral("x"), YamlLiteral("z")))
  }

  test("remove two elements in same mutate block") {
    val result =
      yamlList(YamlLiteral("a"), YamlLiteral("b"), YamlLiteral("c")).mutate {
        remove("/2")
        remove("/1")
      }
    result shouldBe yamlList(YamlLiteral("a"))
  }

  test("remove and set in same mutate block") {
    val result =
      yamlList(YamlLiteral("a"), YamlLiteral("b"), YamlLiteral("c")).mutate {
        remove("/1")
        "/0" to "updated"
      }
    result shouldBe yamlList(YamlLiteral("updated"), YamlLiteral("c"))
  }

  test("remove error: invalid pointer string") {
    shouldThrow<IllegalStateException> { yamlList(YamlLiteral("a")).mutate { remove("notAPointer") } }
  }

  test("remove error: root pointer") {
    shouldThrow<IllegalArgumentException> { yamlList(YamlLiteral("a")).mutate { remove("") } }
  }

  test("remove error: dash segment at leaf") {
    shouldThrow<IllegalArgumentException> { yamlList(YamlLiteral("a")).mutate { remove("/-") } }
  }

  test("remove error: dash segment at intermediate") {
    shouldThrow<IllegalArgumentException> { yamlList(yamlList(YamlLiteral("1"))).mutate { remove("/-/0") } }
  }

  test("remove error: non-integer segment at intermediate inside removeFromList") {
    shouldThrow<IllegalStateException> { yamlList(yamlList(YamlLiteral("x"))).mutate { remove("/foo/0") } }
  }

  test("remove error: negative integer segment at intermediate inside removeFromList") {
    shouldThrow<IllegalStateException> { yamlList(yamlList(YamlLiteral("x"))).mutate { remove("/-1/0") } }
  }

  test("remove error: non-integer segment") {
    shouldThrow<IllegalStateException> { yamlList(YamlLiteral("a")).mutate { remove("/foo") } }
  }

  test("remove error: negative integer segment") {
    shouldThrow<IllegalStateException> { yamlList(YamlLiteral("a")).mutate { remove("/-1") } }
  }

  test("remove error: index out of bounds at leaf") {
    shouldThrow<IndexOutOfBoundsException> { yamlList(YamlLiteral("a")).mutate { remove("/5") } }
  }

  test("remove error: index out of bounds via list to map intermediate") {
    shouldThrow<IndexOutOfBoundsException> { yamlList(yamlMap("x" to YamlLiteral("1"))).mutate { remove("/5/x") } }
  }

  test("remove error: index out of bounds via list to list intermediate") {
    shouldThrow<IndexOutOfBoundsException> { yamlList(yamlList(YamlLiteral("1"))).mutate { remove("/5/0") } }
  }

  test("remove error: primitive at intermediate position") {
    shouldThrow<IllegalStateException> { yamlList(YamlLiteral("a")).mutate { remove("/0/x") } }
  }

  test("remove error: YamlNull at intermediate position") {
    shouldThrow<IllegalStateException> { yamlList(YamlNull).mutate { remove("/0/x") } }
  }

  test("KPointer receiver — set String leaf") {
    val pointer = KPointer.from("/0")
    val result = yamlList(YamlLiteral("Alice")).mutate { pointer to "Bob" }
    result shouldBe yamlList(YamlLiteral("Bob"))
  }

  test("KPointer receiver — set Boolean leaf") {
    val pointer = KPointer.from("/0")
    val result = yamlList(YamlLiteral("false")).mutate { pointer to true }
    (result[0] as YamlLiteral).content shouldBe "true"
  }

  test("KPointer receiver — set Int leaf") {
    val pointer = KPointer.from("/0")
    val result = yamlList(YamlLiteral("0")).mutate { pointer to 42 }
    (result[0] as YamlLiteral).content shouldBe "42"
  }

  test("KPointer receiver — set Long leaf") {
    val pointer = KPointer.from("/0")
    val result = yamlList(YamlLiteral("0")).mutate { pointer to 99L }
    (result[0] as YamlLiteral).content shouldBe "99"
  }

  test("KPointer receiver — set Float leaf") {
    val pointer = KPointer.from("/0")
    val result = yamlList(YamlLiteral("0")).mutate { pointer to 1.5f }
    (result[0] as YamlLiteral).content shouldBe "1.5"
  }

  test("KPointer receiver — set Double leaf") {
    val pointer = KPointer.from("/0")
    val result = yamlList(YamlLiteral("0")).mutate { pointer to 3.14 }
    (result[0] as YamlLiteral).content shouldBe "3.14"
  }

  test("KPointer receiver — set null leaf") {
    val pointer = KPointer.from("/0")
    val result = yamlList(YamlLiteral("old")).mutate { pointer to null }
    result[0] shouldBe YamlNull
  }

  test("KPointer receiver — set YamlElement leaf") {
    val pointer = KPointer.from("/0")
    val elem: YamlElement = YamlLiteral("hello")
    val result = yamlList(YamlLiteral("old")).mutate { pointer to elem.toKpaElement() }
    (result[0] as YamlLiteral).content shouldBe "hello"
  }
}
