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
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import net.mamoe.yamlkt.YamlElement
import net.mamoe.yamlkt.YamlList
import net.mamoe.yamlkt.YamlLiteral
import net.mamoe.yamlkt.YamlMap
import net.mamoe.yamlkt.YamlNull

private val sampleMap: YamlMap =
  YamlMap(
    linkedMapOf<YamlElement, YamlElement>(
      YamlLiteral("name") to YamlLiteral("Alice"),
      YamlLiteral("age") to YamlLiteral("30"),
      YamlLiteral("nullField") to YamlNull,
      YamlLiteral("address") to
        YamlMap(linkedMapOf<YamlElement, YamlElement>(YamlLiteral("city") to YamlLiteral("Springfield"))),
      YamlLiteral("tags") to YamlList(listOf(YamlLiteral("admin"), YamlLiteral("editor"))),
    )
  )

private val sampleList: YamlList =
  YamlList(
    listOf(
      YamlLiteral("first"),
      YamlNull,
      YamlMap(linkedMapOf<YamlElement, YamlElement>(YamlLiteral("k") to YamlLiteral("v"))),
    )
  )

val PointerExtensionsSuite by testSuite {
  testSuite("YamlElement.elementAt(KPointer)") {
    test("returns receiver for ROOT on YamlMap") {
      (sampleMap.elementAt(KPointer.ROOT) as YamlMap) shouldBeSameInstanceAs sampleMap
    }
    test("returns receiver for ROOT on YamlList") {
      (sampleList.elementAt(KPointer.ROOT) as YamlList) shouldBeSameInstanceAs sampleList
    }
    test("navigates into YamlList with index") {
      (sampleList.elementAt(KPointer.from("/0")) as YamlLiteral).content shouldBe "first"
    }
    test("returns YamlNull from YamlList index") { sampleList.elementAt(KPointer.from("/1")) shouldBe YamlNull }
    test("navigates into YamlMap inside YamlList") {
      (sampleList.elementAt(KPointer.from("/2/k")) as YamlLiteral).content shouldBe "v"
    }
    test("returns receiver for ROOT on YamlPrimitive") {
      val p: YamlElement = YamlLiteral("x")
      p.elementAt(KPointer.ROOT) shouldBeSameInstanceAs p
    }
    test("navigates into YamlMap") {
      (sampleMap.elementAt(KPointer.from("/name")) as YamlLiteral).content shouldBe "Alice"
    }
    test("navigates into nested YamlMap") {
      (sampleMap.elementAt(KPointer.from("/address/city")) as YamlLiteral).content shouldBe "Springfield"
    }
    test("navigates into YamlList inside a YamlMap") {
      (sampleMap.elementAt(KPointer.from("/tags/1")) as YamlLiteral).content shouldBe "editor"
    }
    test("returns null for absent key in YamlMap") { sampleMap.elementAt(KPointer.from("/missing")) shouldBe null }
    test("returns null for absent key inside nested YamlMap in YamlList") {
      sampleList.elementAt(KPointer.from("/2/missing")) shouldBe null
    }
    test("throws when navigating through a primitive in YamlMap") {
      shouldThrow<IllegalStateException> { sampleMap.elementAt(KPointer.from("/name/x")) }
    }
    test("throws when navigating into a non-root pointer on a YamlPrimitive") {
      val p: YamlElement = YamlLiteral("1")
      shouldThrow<IllegalStateException> { p.elementAt(KPointer.from("/a")) }
    }
    test("returns YamlNull (not null) for a path resolving to YamlNull") {
      sampleMap.elementAt(KPointer.from("/nullField")) shouldBe YamlNull
    }
  }

  testSuite("YamlElement.contains(KPointer)") {
    test("ROOT contains is true for map") { sampleMap.contains(KPointer.ROOT) shouldBe true }
    test("ROOT contains is true for list") { sampleList.contains(KPointer.ROOT) shouldBe true }
    test("ROOT contains is true for primitive") {
      val p: YamlElement = YamlLiteral("1")
      p.contains(KPointer.ROOT) shouldBe true
    }
    test("non-root contains is false for primitive") {
      val p: YamlElement = YamlLiteral("1")
      p.contains(KPointer.from("/a")) shouldBe false
    }
    test("contains true for present key") { sampleMap.contains(KPointer.from("/name")) shouldBe true }
    test("contains true for YamlNull value") { sampleMap.contains(KPointer.from("/nullField")) shouldBe true }
    test("contains false for absent key") { sampleMap.contains(KPointer.from("/missing")) shouldBe false }
    test("contains true for present list index") { sampleList.contains(KPointer.from("/1")) shouldBe true }
    test("contains false for out-of-bounds list index") { sampleList.contains(KPointer.from("/99")) shouldBe false }
    test("contains supports the in operator") { (KPointer.from("/name") in sampleMap) shouldBe true }
    test("contains false when list access throws for non-integer segment") {
      (KPointer.from("/notAnInt") in sampleList) shouldBe false
    }
  }

  testSuite("YamlElement.elementAt(String)") {
    test("parses via KPointer.from") {
      (sampleMap.elementAt("/address/city") as YamlLiteral).content shouldBe "Springfield"
    }
    test("returns null for absent path") { sampleMap.elementAt("/missing") shouldBe null }
    test("propagates parse errors") { shouldThrow<IllegalArgumentException> { sampleMap.elementAt("..foo") } }
  }

  testSuite("YamlElement.mapAt") {
    test("returns nested YamlMap") {
      sampleMap.mapAt("/address") shouldBe
        YamlMap(linkedMapOf<YamlElement, YamlElement>(YamlLiteral("city") to YamlLiteral("Springfield")))
    }
    test("returns null for absent path") { sampleMap.mapAt("/missing") shouldBe null }
    test("throws when path resolves to YamlList") { shouldThrow<IllegalArgumentException> { sampleMap.mapAt("/tags") } }
    test("throws when path resolves to primitive") {
      shouldThrow<IllegalArgumentException> { sampleMap.mapAt("/name") }
    }
    test("throws when path resolves to YamlNull") {
      shouldThrow<IllegalArgumentException> { sampleMap.mapAt("/nullField") }
    }
    test("KPointer overload behaves the same") {
      sampleMap.mapAt(KPointer.from("/address")) shouldBe sampleMap.mapAt("/address")
    }
  }

  testSuite("YamlElement.listAt") {
    test("returns nested YamlList") {
      sampleMap.listAt("/tags") shouldBe YamlList(listOf(YamlLiteral("admin"), YamlLiteral("editor")))
    }
    test("returns null for absent path") { sampleMap.listAt("/missing") shouldBe null }
    test("throws when path resolves to YamlMap") {
      shouldThrow<IllegalArgumentException> { sampleMap.listAt("/address") }
    }
    test("throws when path resolves to primitive") {
      shouldThrow<IllegalArgumentException> { sampleMap.listAt("/name") }
    }
    test("throws when path resolves to YamlNull") {
      shouldThrow<IllegalArgumentException> { sampleMap.listAt("/nullField") }
    }
    test("KPointer overload behaves the same") {
      sampleMap.listAt(KPointer.from("/tags")) shouldBe sampleMap.listAt("/tags")
    }
  }

  testSuite("YamlElement.primitiveAt") {
    test("returns String literal") { (sampleMap.primitiveAt("/name") as YamlLiteral).content shouldBe "Alice" }
    test("returns numeric literal") { (sampleMap.primitiveAt("/age") as YamlLiteral).content shouldBe "30" }
    test("returns YamlNull as a YamlPrimitive") { sampleMap.primitiveAt("/nullField") shouldBe YamlNull }
    test("returns null for absent path") { sampleMap.primitiveAt("/missing") shouldBe null }
    test("throws when path resolves to YamlMap") {
      shouldThrow<IllegalArgumentException> { sampleMap.primitiveAt("/address") }
    }
    test("throws when path resolves to YamlList") {
      shouldThrow<IllegalArgumentException> { sampleMap.primitiveAt("/tags") }
    }
    test("KPointer overload behaves the same") {
      sampleMap.primitiveAt(KPointer.from("/name")) shouldBe sampleMap.primitiveAt("/name")
    }
  }

  testSuite("KPointer.fromJsPath resolution") {
    test("bare identifier resolves the same as the equivalent RFC 6901 pointer") {
      sampleMap.elementAt(KPointer.fromJsPath("name")) shouldBe sampleMap.elementAt(KPointer.from("/name"))
    }
    test("dot-separated path resolves the same as the equivalent RFC 6901 pointer") {
      sampleMap.elementAt(KPointer.fromJsPath("address.city")) shouldBe
        sampleMap.elementAt(KPointer.from("/address/city"))
    }
    test("numeric bracket index resolves the same as the equivalent RFC 6901 pointer") {
      sampleMap.elementAt(KPointer.fromJsPath("tags[1]")) shouldBe sampleMap.elementAt(KPointer.from("/tags/1"))
    }
  }

  testSuite("YamlMap.mutate") {
    test("returns a YamlMap (concrete type preserved)") {
      val result =
        YamlMap(linkedMapOf<YamlElement, YamlElement>(YamlLiteral("a") to YamlLiteral("1"))).mutate { "/a" to 2 }
      result.shouldBeInstanceOf<YamlMap>()
      (result[YamlLiteral("a")] as YamlLiteral).content shouldBe "2"
    }
    test("empty block returns an equal YamlMap") {
      val original = YamlMap(linkedMapOf<YamlElement, YamlElement>(YamlLiteral("a") to YamlLiteral("1")))
      val result = original.mutate {}
      result shouldBe original
    }
    test("supports remove and set in the same block") {
      val result =
        YamlMap(
            linkedMapOf<YamlElement, YamlElement>(
              YamlLiteral("a") to YamlLiteral("1"),
              YamlLiteral("b") to YamlLiteral("2"),
            )
          )
          .mutate {
            remove("/a")
            "/b" to 99
          }
      result shouldBe YamlMap(linkedMapOf<YamlElement, YamlElement>(YamlLiteral("b") to YamlLiteral("99")))
    }
  }

  testSuite("YamlList.mutate") {
    test("returns a YamlList (concrete type preserved)") {
      val result = YamlList(listOf(YamlLiteral("x"))).mutate { "/0" to "y" }
      result.shouldBeInstanceOf<YamlList>()
      (result[0] as YamlLiteral).content shouldBe "y"
    }
    test("supports append via '-' segment") {
      val result = YamlList(listOf(YamlLiteral("a"))).mutate { "/-" to "b" }
      result shouldBe YamlList(listOf(YamlLiteral("a"), YamlLiteral("b")))
    }
  }
}
