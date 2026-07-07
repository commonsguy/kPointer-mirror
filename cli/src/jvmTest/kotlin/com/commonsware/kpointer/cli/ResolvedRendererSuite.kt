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

package com.commonsware.kpointer.cli

import com.commonsware.kpointer.adapter.BackedKpaElement
import com.commonsware.kpointer.adapter.KpaElement
import com.commonsware.kpointer.adapter.KpaList
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.matchers.shouldBe

val ResolvedRendererSuite by testSuite {
  // renderHuman — primitives
  test("renderHuman string primitive returns unquoted string") {
    val element = DocumentParser.parse(DocumentFormat.JSON, "\"hello\"")

    ResolvedRenderer.renderHuman(element) shouldBe "hello"
  }

  test("renderHuman number primitive returns decimal string") {
    val element = DocumentParser.parse(DocumentFormat.JSON, "42")

    ResolvedRenderer.renderHuman(element) shouldBe "42"
  }

  test("renderHuman boolean primitive returns literal") {
    val element = DocumentParser.parse(DocumentFormat.JSON, "true")

    ResolvedRenderer.renderHuman(element) shouldBe "true"
  }

  test("renderHuman null primitive returns null literal") {
    val element = DocumentParser.parse(DocumentFormat.JSON, "null")

    ResolvedRenderer.renderHuman(element) shouldBe "null"
  }

  // renderHuman — containers
  test("renderHuman flat struct returns compact JSON") {
    val element = DocumentParser.parse(DocumentFormat.JSON, """{"a":"hello","b":42}""")

    ResolvedRenderer.renderHuman(element) shouldBe """{"a":"hello","b":42}"""
  }

  test("renderHuman flat list returns compact JSON") {
    val element = DocumentParser.parse(DocumentFormat.JSON, """["a",1]""")

    ResolvedRenderer.renderHuman(element) shouldBe """["a",1]"""
  }

  test("renderHuman nested struct returns compact JSON") {
    val element = DocumentParser.parse(DocumentFormat.JSON, """{"x":{"y":true}}""")

    ResolvedRenderer.renderHuman(element) shouldBe """{"x":{"y":true}}"""
  }

  // renderModel — primitives
  test("renderModel string primitive produces kind/value model") {
    val element = DocumentParser.parse(DocumentFormat.JSON, "\"hello\"")

    ResolvedRenderer.renderModel(element).toString() shouldBe """{"kind":"string","value":"hello"}"""
  }

  test("renderModel integer primitive produces kind/value model") {
    val element = DocumentParser.parse(DocumentFormat.JSON, "1")

    ResolvedRenderer.renderModel(element).toString() shouldBe """{"kind":"number","value":1}"""
  }

  test("renderModel boolean primitive produces kind/value model") {
    val element = DocumentParser.parse(DocumentFormat.JSON, "true")

    ResolvedRenderer.renderModel(element).toString() shouldBe """{"kind":"boolean","value":true}"""
  }

  test("renderModel null primitive produces kind/value model") {
    val element = DocumentParser.parse(DocumentFormat.JSON, "null")

    ResolvedRenderer.renderModel(element).toString() shouldBe """{"kind":"null","value":null}"""
  }

  // renderModel — containers
  test("renderModel flat struct produces nested kind/value model") {
    val element = DocumentParser.parse(DocumentFormat.JSON, """{"a":"hello"}""")

    ResolvedRenderer.renderModel(element).toString() shouldBe
      """{"kind":"struct","value":{"a":{"kind":"string","value":"hello"}}}"""
  }

  test("renderModel flat list produces nested kind/value model") {
    val element = DocumentParser.parse(DocumentFormat.JSON, """["a",1]""")

    ResolvedRenderer.renderModel(element).toString() shouldBe
      """{"kind":"list","value":[{"kind":"string","value":"a"},{"kind":"number","value":1}]}"""
  }

  test("renderModel nested struct produces recursive kind/value model") {
    val element = DocumentParser.parse(DocumentFormat.JSON, """{"x":{"y":true}}""")

    ResolvedRenderer.renderModel(element).toString() shouldBe
      """{"kind":"struct","value":{"x":{"kind":"struct","value":{"y":{"kind":"boolean","value":true}}}}}"""
  }

  test("renderModel float primitive produces kind/value model") {
    val element = DocumentParser.parse(DocumentFormat.JSON, "1.5")

    ResolvedRenderer.renderModel(element).toString() shouldBe """{"kind":"number","value":1.5}"""
  }

  // renderHuman — jsonValue container paths

  test("renderHuman struct containing float returns compact JSON") {
    val element = DocumentParser.parse(DocumentFormat.JSON, """{"a":1.5}""")

    ResolvedRenderer.renderHuman(element) shouldBe """{"a":1.5}"""
  }

  test("renderHuman struct containing list returns compact JSON") {
    val element = DocumentParser.parse(DocumentFormat.JSON, """{"a":[1,2]}""")

    ResolvedRenderer.renderHuman(element) shouldBe """{"a":[1,2]}"""
  }

  // else -> error(...) branches — BackedKpaElement that is none of the three known subtypes

  test("renderHuman throws on unexpected KpaElement type") {
    class UnknownElement : BackedKpaElement<String> {
      override val backing = ""
    }

    runCatching { ResolvedRenderer.renderHuman(UnknownElement()) }.isFailure shouldBe true
  }

  test("renderModel throws on unexpected KpaElement type") {
    class UnknownElement : BackedKpaElement<String> {
      override val backing = ""
    }

    runCatching { ResolvedRenderer.renderModel(UnknownElement()) }.isFailure shouldBe true
  }

  test("renderHuman throws when list contains unexpected KpaElement type") {
    class UnknownElement : BackedKpaElement<String> {
      override val backing = ""
    }

    val fakeList =
      object : KpaList {
        override fun get(index: Int): KpaElement = UnknownElement()

        override val size = 1

        override fun toList(): List<KpaElement> = listOf(UnknownElement())
      }

    runCatching { ResolvedRenderer.renderHuman(fakeList) }.isFailure shouldBe true
  }

  // cross-format byte-identical assertion
  test("JSON and equivalent YAML produce byte-identical renderModel output") {
    val jsonElement = DocumentParser.parse(DocumentFormat.JSON, """{"a": 1}""")
    val yamlElement = DocumentParser.parse(DocumentFormat.YAML, "a: 1")

    ResolvedRenderer.renderModel(jsonElement) shouldBe ResolvedRenderer.renderModel(yamlElement)
  }
}
