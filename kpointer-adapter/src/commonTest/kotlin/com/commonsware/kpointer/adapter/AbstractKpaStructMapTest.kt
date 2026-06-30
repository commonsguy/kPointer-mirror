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

private class PassthroughStructMap(map: Map<String, KpaElement>) : AbstractKpaStructMap<KpaElement>(map) {
  override fun wrapElement(element: KpaElement): KpaElement = element

  override val factory: KpaElementFactory
    get() = SimpleElementFactory
}

val AbstractKpaStructMapSuite by testSuite {
  val x = SimplePrimitive("x")
  val y = SimplePrimitive("y")
  val struct = PassthroughStructMap(mapOf("a" to x, "b" to y))

  test("get returns value for present key") { struct["a"] shouldBe x }
  test("get returns null for absent key") { struct["z"] shouldBe null }
  test("contains is true for present key") { struct.contains("b") shouldBe true }
  test("contains is false for absent key") { struct.contains("z") shouldBe false }
  test("keys returns all keys") { struct.keys shouldBe setOf("a", "b") }

  test("toMap returns all entries") { struct.toMap() shouldBe mapOf("a" to x, "b" to y) }
}
