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

private class FixedStringPrimitive(override val content: String) : StringKpaPrimitive()

val StringKpaPrimitiveSuite by testSuite {
  val prim = FixedStringPrimitive("hello")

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
