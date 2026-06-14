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

import de.infix.testBalloon.framework.core.testSuite
import io.kotest.matchers.shouldBe

val SimplePrimitiveSuite by testSuite {
  testSuite("String value") {
    val prim = SimplePrimitive("hello")

    test("isString is true") { prim.isString shouldBe true }
    test("isBoolean is false") { prim.isBoolean shouldBe false }
    test("isNumber is false") { prim.isNumber shouldBe false }
    test("isNull is false") { prim.isNull shouldBe false }
    test("stringOrNull returns content") { prim.stringOrNull shouldBe "hello" }
    test("booleanOrNull returns null") { prim.booleanOrNull shouldBe null }
    test("doubleOrNull returns null") { prim.doubleOrNull shouldBe null }
    test("longOrNull returns null") { prim.longOrNull shouldBe null }
    test("renderedString returns content") { prim.renderedString() shouldBe "hello" }
  }

  testSuite("Boolean value") {
    val prim = SimplePrimitive(true)

    test("isString is false") { prim.isString shouldBe false }
    test("isBoolean is true") { prim.isBoolean shouldBe true }
    test("isNumber is false") { prim.isNumber shouldBe false }
    test("isNull is false") { prim.isNull shouldBe false }
    test("stringOrNull returns null") { prim.stringOrNull shouldBe null }
    test("booleanOrNull returns value") { prim.booleanOrNull shouldBe true }
    test("doubleOrNull returns null") { prim.doubleOrNull shouldBe null }
    test("longOrNull returns null") { prim.longOrNull shouldBe null }
    test("renderedString returns true") { prim.renderedString() shouldBe "true" }
  }

  testSuite("Int value") {
    val prim = SimplePrimitive(42)

    test("isString is false") { prim.isString shouldBe false }
    test("isBoolean is false") { prim.isBoolean shouldBe false }
    test("isNumber is true") { prim.isNumber shouldBe true }
    test("isNull is false") { prim.isNull shouldBe false }
    test("stringOrNull returns null") { prim.stringOrNull shouldBe null }
    test("booleanOrNull returns null") { prim.booleanOrNull shouldBe null }
    test("doubleOrNull returns 42.0") { prim.doubleOrNull shouldBe 42.0 }
    test("longOrNull returns 42L") { prim.longOrNull shouldBe 42L }
    test("renderedString returns 42") { prim.renderedString() shouldBe "42" }
  }

  testSuite("Long value") {
    val prim = SimplePrimitive(99L)

    test("isNumber is true") { prim.isNumber shouldBe true }
    test("doubleOrNull returns 99.0") { prim.doubleOrNull shouldBe 99.0 }
    test("longOrNull returns 99L") { prim.longOrNull shouldBe 99L }
    test("renderedString returns 99") { prim.renderedString() shouldBe "99" }
  }

  testSuite("Float value") {
    val prim = SimplePrimitive(1.5f)

    test("isNumber is true") { prim.isNumber shouldBe true }
    test("doubleOrNull returns 1.5") { prim.doubleOrNull shouldBe 1.5 }
    test("longOrNull returns null") { prim.longOrNull shouldBe null }
    test("renderedString returns 1.5") { prim.renderedString() shouldBe "1.5" }
  }

  testSuite("Double value") {
    val prim = SimplePrimitive(3.14)

    test("isNumber is true") { prim.isNumber shouldBe true }
    test("doubleOrNull returns 3.14") { prim.doubleOrNull shouldBe 3.14 }
    test("longOrNull returns null") { prim.longOrNull shouldBe null }
    test("renderedString returns 3.14") { prim.renderedString() shouldBe "3.14" }
  }

  testSuite("null value") {
    val prim = SimplePrimitive(null)

    test("isString is false") { prim.isString shouldBe false }
    test("isBoolean is false") { prim.isBoolean shouldBe false }
    test("isNumber is false") { prim.isNumber shouldBe false }
    test("isNull is true") { prim.isNull shouldBe true }
    test("stringOrNull returns null") { prim.stringOrNull shouldBe null }
    test("booleanOrNull returns null") { prim.booleanOrNull shouldBe null }
    test("doubleOrNull returns null") { prim.doubleOrNull shouldBe null }
    test("longOrNull returns null") { prim.longOrNull shouldBe null }
    test("renderedString returns null") { prim.renderedString() shouldBe "null" }
  }
}
