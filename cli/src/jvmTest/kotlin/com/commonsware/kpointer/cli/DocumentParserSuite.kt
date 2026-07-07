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

import com.commonsware.kpointer.adapter.KpaStruct
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.serialization.SerializationException
import net.mamoe.yamlkt.YamlDecodingException

val DocumentParserSuite by testSuite {
  test("fromExtension json") { DocumentFormat.fromExtension("json") shouldBe DocumentFormat.JSON }

  test("fromExtension JSON uppercase") { DocumentFormat.fromExtension("JSON") shouldBe DocumentFormat.JSON }

  test("fromExtension yaml") { DocumentFormat.fromExtension("yaml") shouldBe DocumentFormat.YAML }

  test("fromExtension yml") { DocumentFormat.fromExtension("yml") shouldBe DocumentFormat.YAML }

  test("fromExtension xml") { DocumentFormat.fromExtension("xml") shouldBe DocumentFormat.XML }

  test("fromExtension html") { DocumentFormat.fromExtension("html") shouldBe DocumentFormat.HTML }

  test("fromExtension htm") { DocumentFormat.fromExtension("htm") shouldBe DocumentFormat.HTML }

  test("fromExtension unknown returns null") { DocumentFormat.fromExtension("txt") shouldBe null }

  test("parse JSON struct produces KpaStruct") {
    DocumentParser.parse(DocumentFormat.JSON, """{"a": 1}""").shouldBeInstanceOf<KpaStruct>()
  }

  test("parse YAML struct produces KpaStruct") {
    DocumentParser.parse(DocumentFormat.YAML, "a: 1").shouldBeInstanceOf<KpaStruct>()
  }

  test("parse XML produces KpaStruct") {
    DocumentParser.parse(DocumentFormat.XML, "<root><item/></root>").shouldBeInstanceOf<KpaStruct>()
  }

  test("parse HTML produces KpaStruct") {
    DocumentParser.parse(DocumentFormat.HTML, "<html><body><p>hello</p></body></html>").shouldBeInstanceOf<KpaStruct>()
  }

  test("parse malformed JSON propagates SerializationException") {
    shouldThrow<SerializationException> { DocumentParser.parse(DocumentFormat.JSON, "not json at all") }
  }

  test("parse malformed YAML propagates YamlDecodingException") {
    shouldThrow<YamlDecodingException> { DocumentParser.parse(DocumentFormat.YAML, "{broken: yaml:") }
  }
}
