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

val YamlMapMutationScopeSuite by testSuite {
  test("empty lambda returns new equal instance") {
    val original = yamlMap("a" to YamlLiteral("1"), "b" to YamlLiteral("2"))
    val result = original.mutate {}
    result shouldBe original
    result shouldNotBeSameInstanceAs original
  }

  test("replace String leaf") {
    val result = yamlMap("name" to YamlLiteral("Alice")).mutate { "/name" to "Bob" }
    result shouldBe yamlMap("name" to YamlLiteral("Bob"))
  }

  test("replace Boolean leaf") {
    val result = yamlMap("flag" to YamlLiteral("false")).mutate { "/flag" to true }
    (result[YamlLiteral("flag")] as YamlLiteral).content shouldBe "true"
  }

  test("replace Int leaf") {
    val result = yamlMap("n" to YamlLiteral("0")).mutate { "/n" to 42 }
    (result[YamlLiteral("n")] as YamlLiteral).content shouldBe "42"
  }

  test("replace Long leaf") {
    val result = yamlMap("n" to YamlLiteral("0")).mutate { "/n" to 99L }
    (result[YamlLiteral("n")] as YamlLiteral).content shouldBe "99"
  }

  test("replace Float leaf") {
    val result = yamlMap("n" to YamlLiteral("0")).mutate { "/n" to 1.5f }
    (result[YamlLiteral("n")] as YamlLiteral).content shouldBe "1.5"
  }

  test("replace Double leaf") {
    val result = yamlMap("n" to YamlLiteral("0")).mutate { "/n" to 3.14 }
    (result[YamlLiteral("n")] as YamlLiteral).content shouldBe "3.14"
  }

  test("replace null leaf") {
    val result = yamlMap("x" to YamlLiteral("old")).mutate { "/x" to null }
    result[YamlLiteral("x")] shouldBe YamlNull
  }

  test("replace via YamlElement variable") {
    val elem: YamlElement = YamlLiteral("hello")
    val result = yamlMap("x" to YamlLiteral("old")).mutate { "/x" to elem.toKpaElement() }
    (result[YamlLiteral("x")] as YamlLiteral).content shouldBe "hello"
  }

  test("replace via YamlNull typed as YamlElement") {
    val elem: YamlElement = YamlNull
    val result = yamlMap("x" to YamlLiteral("old")).mutate { "/x" to elem.toKpaElement() }
    result[YamlLiteral("x")] shouldBe YamlNull
  }

  test("replace leaf with YamlMap") {
    val inner = yamlMap("k" to YamlLiteral("v"))
    val result = yamlMap("x" to YamlLiteral("old")).mutate { "/x" to inner.toKpaElement() }
    result[YamlLiteral("x")] shouldBe inner
  }

  test("replace leaf with YamlList") {
    val inner = yamlList(YamlLiteral("1"), YamlLiteral("2"))
    val result = yamlMap("x" to YamlLiteral("old")).mutate { "/x" to inner.toKpaElement() }
    result[YamlLiteral("x")] shouldBe inner
  }

  test("insert new key at leaf level") {
    val result = yamlMap("existing" to YamlLiteral("value")).mutate { "/newKey" to "newValue" }
    (result[YamlLiteral("newKey")] as YamlLiteral).content shouldBe "newValue"
    (result[YamlLiteral("existing")] as YamlLiteral).content shouldBe "value"
  }

  test("navigate through nested YamlMap at intermediate") {
    val result =
      yamlMap("address" to yamlMap("city" to YamlLiteral("Springfield"))).mutate { "/address/city" to "Shelbyville" }
    val address = result[YamlLiteral("address")] as YamlMap
    (address[YamlLiteral("city")] as YamlLiteral).content shouldBe "Shelbyville"
  }

  test("navigate through nested YamlList at intermediate") {
    val result =
      yamlMap("scores" to yamlList(YamlLiteral("10"), YamlLiteral("20"), YamlLiteral("30"))).mutate {
        "/scores/1" to 99
      }
    val scores = result[YamlLiteral("scores")] as YamlList
    (scores[1] as YamlLiteral).content shouldBe "99"
  }

  test("navigate through mixed nesting map to list to map") {
    val result =
      yamlMap("items" to yamlList(yamlMap("name" to YamlLiteral("Alpha")))).mutate { "/items/0/name" to "Beta" }
    val items = result[YamlLiteral("items")] as YamlList
    val first = items[0] as YamlMap
    (first[YamlLiteral("name")] as YamlLiteral).content shouldBe "Beta"
  }

  test("dash at intermediate position in nested list") {
    shouldThrow<IllegalArgumentException> {
      yamlMap("arr" to yamlList(yamlList(YamlLiteral("1")))).mutate { "/arr/-/0" to 99 }
    }
  }

  test("out-of-bounds list index when list is nested inside map") {
    shouldThrow<IndexOutOfBoundsException> {
      yamlMap("scores" to yamlList(YamlLiteral("10"))).mutate { "/scores/5" to 99 }
    }
  }

  test("multiple mutations in single block") {
    val result =
      yamlMap("a" to YamlLiteral("1"), "b" to YamlLiteral("2"), "c" to YamlLiteral("3")).mutate {
        "/a" to 10
        "/c" to 30
      }
    result shouldBe yamlMap("a" to YamlLiteral("10"), "b" to YamlLiteral("2"), "c" to YamlLiteral("30"))
  }

  test("dispatcher accepts dot-notation pointer as valid") {
    val result = yamlMap("x" to YamlLiteral("1")).mutate { "notAPointer" to "value" }
    result shouldBe yamlMap("x" to YamlLiteral("1"), "notAPointer" to YamlLiteral("value"))
  }

  test("error: root pointer") {
    shouldThrow<IllegalArgumentException> { yamlMap("x" to YamlLiteral("1")).mutate { "" to "x" } }
  }

  test("error: absent key at intermediate position") {
    shouldThrow<IllegalStateException> { yamlMap("x" to YamlLiteral("1")).mutate { "/missing/key" to "y" } }
  }

  test("error: intermediate node is YamlPrimitive") {
    shouldThrow<IllegalStateException> { yamlMap("x" to YamlLiteral("a")).mutate { "/x/y" to "b" } }
  }

  test("error: intermediate node is YamlNull") {
    shouldThrow<IllegalStateException> { yamlMap("x" to YamlNull).mutate { "/x/y" to "b" } }
  }

  test("error: negative list index when list is nested inside map") {
    shouldThrow<IllegalStateException> {
      yamlMap("scores" to yamlList(YamlLiteral("10"))).mutate { "/scores/-1" to 99 }
    }
  }

  test("navigate through 3-level nested maps") {
    val result = yamlMap("a" to yamlMap("b" to yamlMap("c" to YamlLiteral("old")))).mutate { "/a/b/c" to "new" }
    val a = result[YamlLiteral("a")] as YamlMap
    val b = a[YamlLiteral("b")] as YamlMap
    (b[YamlLiteral("c")] as YamlLiteral).content shouldBe "new"
  }

  test("navigate from nested map through list") {
    val result =
      yamlMap("a" to yamlMap("b" to yamlList(YamlLiteral("10"), YamlLiteral("20")))).mutate { "/a/b/1" to 99 }
    val a = result[YamlLiteral("a")] as YamlMap
    val b = a[YamlLiteral("b")] as YamlList
    (b[1] as YamlLiteral).content shouldBe "99"
  }

  test("error: non-navigable node inside nested map") {
    shouldThrow<IllegalStateException> {
      yamlMap("a" to yamlMap("b" to YamlLiteral("primitive"))).mutate { "/a/b/c" to "x" }
    }
  }

  test("error: absent key inside nested map") {
    shouldThrow<IllegalStateException> { yamlMap("a" to yamlMap()).mutate { "/a/b/c" to "x" } }
  }

  // --- remove() tests ---

  test("remove existing key at depth 1 via String overload") {
    val result = yamlMap("a" to YamlLiteral("keep"), "b" to YamlLiteral("remove")).mutate { remove("/b") }
    result shouldBe yamlMap("a" to YamlLiteral("keep"))
  }

  test("remove existing key at depth 1 via KPointer overload") {
    val result =
      yamlMap("a" to YamlLiteral("keep"), "b" to YamlLiteral("remove")).mutate { remove(KPointer.from("/b")) }
    result shouldBe yamlMap("a" to YamlLiteral("keep"))
  }

  test("remove key nested inside YamlMap") {
    val result =
      yamlMap("address" to yamlMap("city" to YamlLiteral("Springfield"), "zip" to YamlLiteral("12345"))).mutate {
        remove("/address/city")
      }
    result shouldBe yamlMap("address" to yamlMap("zip" to YamlLiteral("12345")))
  }

  test("remove key navigating through YamlList intermediate") {
    val result =
      yamlMap("items" to yamlList(yamlMap("name" to YamlLiteral("Alice"), "temp" to YamlLiteral("delete")))).mutate {
        remove("/items/0/temp")
      }
    result shouldBe yamlMap("items" to yamlList(yamlMap("name" to YamlLiteral("Alice"))))
  }

  test("remove key whose value is a YamlMap") {
    val result =
      yamlMap("a" to YamlLiteral("keep"), "nested" to yamlMap("x" to YamlLiteral("1"))).mutate { remove("/nested") }
    result shouldBe yamlMap("a" to YamlLiteral("keep"))
  }

  test("remove key whose value is a YamlList") {
    val result =
      yamlMap("a" to YamlLiteral("keep"), "items" to yamlList(YamlLiteral("1"), YamlLiteral("2"))).mutate {
        remove("/items")
      }
    result shouldBe yamlMap("a" to YamlLiteral("keep"))
  }

  test("remove two keys in same mutate block") {
    val result =
      yamlMap("a" to YamlLiteral("keep"), "b" to YamlLiteral("remove1"), "c" to YamlLiteral("remove2")).mutate {
        remove("/b")
        remove("/c")
      }
    result shouldBe yamlMap("a" to YamlLiteral("keep"))
  }

  test("remove and set in same mutate block") {
    val result =
      yamlMap("a" to YamlLiteral("keep"), "b" to YamlLiteral("remove")).mutate {
        remove("/b")
        "/a" to "updated"
      }
    result shouldBe yamlMap("a" to YamlLiteral("updated"))
  }

  test("remove error: invalid pointer string") {
    shouldThrow<IllegalArgumentException> { yamlMap("x" to YamlLiteral("1")).mutate { remove("notAPointer") } }
  }

  test("remove error: root pointer") {
    shouldThrow<IllegalArgumentException> { yamlMap("x" to YamlLiteral("1")).mutate { remove("") } }
  }

  test("remove error: key not found at leaf depth 1") {
    shouldThrow<IllegalArgumentException> { yamlMap("a" to YamlLiteral("1")).mutate { remove("/missing") } }
  }

  test("remove error: key not found at leaf depth 2+") {
    shouldThrow<IllegalArgumentException> {
      yamlMap("a" to yamlMap("b" to YamlLiteral("1"))).mutate { remove("/a/missing") }
    }
  }

  test("remove error: absent key at intermediate position") {
    shouldThrow<IllegalStateException> { yamlMap("x" to YamlLiteral("1")).mutate { remove("/missing/key") } }
  }

  test("remove error: primitive at intermediate position") {
    shouldThrow<IllegalStateException> { yamlMap("x" to YamlLiteral("a")).mutate { remove("/x/y") } }
  }

  test("remove error: YamlNull at intermediate position") {
    shouldThrow<IllegalStateException> { yamlMap("x" to YamlNull).mutate { remove("/x/y") } }
  }

  test("remove error: index out of bounds via nested YamlList intermediate") {
    shouldThrow<IndexOutOfBoundsException> {
      yamlMap("scores" to yamlList(YamlLiteral("10"))).mutate { remove("/scores/5") }
    }
  }

  test("KPointer receiver — set String leaf") {
    val pointer = KPointer.from("/name")
    val result = yamlMap("name" to YamlLiteral("Alice")).mutate { pointer to "Bob" }
    result shouldBe yamlMap("name" to YamlLiteral("Bob"))
  }

  test("KPointer receiver — set Boolean leaf") {
    val pointer = KPointer.from("/flag")
    val result = yamlMap("flag" to YamlLiteral("false")).mutate { pointer to true }
    (result[YamlLiteral("flag")] as YamlLiteral).content shouldBe "true"
  }

  test("KPointer receiver — set Int leaf") {
    val pointer = KPointer.from("/n")
    val result = yamlMap("n" to YamlLiteral("0")).mutate { pointer to 42 }
    (result[YamlLiteral("n")] as YamlLiteral).content shouldBe "42"
  }

  test("KPointer receiver — set Long leaf") {
    val pointer = KPointer.from("/n")
    val result = yamlMap("n" to YamlLiteral("0")).mutate { pointer to 99L }
    (result[YamlLiteral("n")] as YamlLiteral).content shouldBe "99"
  }

  test("KPointer receiver — set Float leaf") {
    val pointer = KPointer.from("/n")
    val result = yamlMap("n" to YamlLiteral("0")).mutate { pointer to 1.5f }
    (result[YamlLiteral("n")] as YamlLiteral).content shouldBe "1.5"
  }

  test("KPointer receiver — set Double leaf") {
    val pointer = KPointer.from("/n")
    val result = yamlMap("n" to YamlLiteral("0")).mutate { pointer to 3.14 }
    (result[YamlLiteral("n")] as YamlLiteral).content shouldBe "3.14"
  }

  test("KPointer receiver — set null leaf") {
    val pointer = KPointer.from("/x")
    val result = yamlMap("x" to YamlLiteral("old")).mutate { pointer to null }
    result[YamlLiteral("x")] shouldBe YamlNull
  }

  test("KPointer receiver — set YamlElement leaf") {
    val pointer = KPointer.from("/x")
    val elem: YamlElement = YamlLiteral("hello")
    val result = yamlMap("x" to YamlLiteral("old")).mutate { pointer to elem.toKpaElement() }
    (result[YamlLiteral("x")] as YamlLiteral).content shouldBe "hello"
  }
}
