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

import de.infix.testBalloon.framework.core.testSuite
import io.kotest.matchers.shouldBe
import net.mamoe.yamlkt.YamlLiteral
import net.mamoe.yamlkt.YamlNull

val YamlPrimitiveAdapterSuite by testSuite {
  testSuite("String literal (non-bool, non-number)") {
    val adapter = YamlPrimitiveAdapter(YamlLiteral("hello"))

    test("isString is true") { adapter.isString shouldBe true }
    test("isBoolean is false") { adapter.isBoolean shouldBe false }
    test("isNumber is false") { adapter.isNumber shouldBe false }
    test("isNull is false") { adapter.isNull shouldBe false }
    test("stringOrNull returns content") { adapter.stringOrNull shouldBe "hello" }
    test("booleanOrNull returns null") { adapter.booleanOrNull shouldBe null }
    test("doubleOrNull returns null") { adapter.doubleOrNull shouldBe null }
    test("longOrNull returns null") { adapter.longOrNull shouldBe null }
    test("renderedString returns content") { adapter.renderedString() shouldBe "hello" }
  }

  testSuite("Boolean literal — true (lowercase)") {
    val adapter = YamlPrimitiveAdapter(YamlLiteral("true"))

    test("isBoolean is true") { adapter.isBoolean shouldBe true }
    test("booleanOrNull is true") { adapter.booleanOrNull shouldBe true }
    test("isString is false") { adapter.isString shouldBe false }
    test("isNumber is false") { adapter.isNumber shouldBe false }
    test("longOrNull is null") { adapter.longOrNull shouldBe null }
    test("renderedString returns true") { adapter.renderedString() shouldBe "true" }
  }

  testSuite("Boolean literal — True (capitalized)") {
    val adapter = YamlPrimitiveAdapter(YamlLiteral("True"))

    test("isBoolean is true") { adapter.isBoolean shouldBe true }
    test("booleanOrNull is true") { adapter.booleanOrNull shouldBe true }
  }

  testSuite("Boolean literal — TRUE (uppercase)") {
    val adapter = YamlPrimitiveAdapter(YamlLiteral("TRUE"))

    test("isBoolean is true") { adapter.isBoolean shouldBe true }
    test("booleanOrNull is true") { adapter.booleanOrNull shouldBe true }
  }

  testSuite("Boolean literal — false (lowercase)") {
    val adapter = YamlPrimitiveAdapter(YamlLiteral("false"))

    test("isBoolean is true") { adapter.isBoolean shouldBe true }
    test("booleanOrNull is false") { adapter.booleanOrNull shouldBe false }
  }

  testSuite("Boolean literal — False (capitalized)") {
    val adapter = YamlPrimitiveAdapter(YamlLiteral("False"))

    test("isBoolean is true") { adapter.isBoolean shouldBe true }
    test("booleanOrNull is false") { adapter.booleanOrNull shouldBe false }
  }

  testSuite("Boolean literal — FALSE (uppercase)") {
    val adapter = YamlPrimitiveAdapter(YamlLiteral("FALSE"))

    test("isBoolean is true") { adapter.isBoolean shouldBe true }
    test("booleanOrNull is false") { adapter.booleanOrNull shouldBe false }
  }

  testSuite("YAML 1.1 boolean variants are treated as strings") {
    test("'yes' is a string, not a boolean") {
      val adapter = YamlPrimitiveAdapter(YamlLiteral("yes"))
      adapter.isString shouldBe true
      adapter.isBoolean shouldBe false
      adapter.stringOrNull shouldBe "yes"
    }
    test("'no' is a string, not a boolean") {
      val adapter = YamlPrimitiveAdapter(YamlLiteral("no"))
      adapter.isString shouldBe true
      adapter.isBoolean shouldBe false
    }
    test("'on' is a string, not a boolean") {
      val adapter = YamlPrimitiveAdapter(YamlLiteral("on"))
      adapter.isString shouldBe true
      adapter.isBoolean shouldBe false
    }
    test("'off' is a string, not a boolean") {
      val adapter = YamlPrimitiveAdapter(YamlLiteral("off"))
      adapter.isString shouldBe true
      adapter.isBoolean shouldBe false
    }
  }

  testSuite("Integer literal") {
    val adapter = YamlPrimitiveAdapter(YamlLiteral("42"))

    test("isString is false") { adapter.isString shouldBe false }
    test("isBoolean is false") { adapter.isBoolean shouldBe false }
    test("isNumber is true") { adapter.isNumber shouldBe true }
    test("isNull is false") { adapter.isNull shouldBe false }
    test("stringOrNull returns null") { adapter.stringOrNull shouldBe null }
    test("booleanOrNull returns null") { adapter.booleanOrNull shouldBe null }
    test("doubleOrNull returns 42.0") { adapter.doubleOrNull shouldBe 42.0 }
    test("longOrNull returns 42L") { adapter.longOrNull shouldBe 42L }
    test("renderedString returns 42") { adapter.renderedString() shouldBe "42" }
  }

  testSuite("Fractional literal") {
    val adapter = YamlPrimitiveAdapter(YamlLiteral("3.14"))

    test("isNumber is true") { adapter.isNumber shouldBe true }
    test("doubleOrNull returns 3.14") { adapter.doubleOrNull shouldBe 3.14 }
    test("longOrNull returns null") { adapter.longOrNull shouldBe null }
    test("renderedString returns 3.14") { adapter.renderedString() shouldBe "3.14" }
  }

  testSuite("Null literal") {
    val adapter = YamlPrimitiveAdapter(YamlNull)

    test("isString is false") { adapter.isString shouldBe false }
    test("isBoolean is false") { adapter.isBoolean shouldBe false }
    test("isNumber is false") { adapter.isNumber shouldBe false }
    test("isNull is true") { adapter.isNull shouldBe true }
    test("stringOrNull returns null") { adapter.stringOrNull shouldBe null }
    test("booleanOrNull returns null") { adapter.booleanOrNull shouldBe null }
    test("doubleOrNull returns null") { adapter.doubleOrNull shouldBe null }
    test("longOrNull returns null") { adapter.longOrNull shouldBe null }
    test("renderedString returns null") { adapter.renderedString() shouldBe "null" }
  }
}
