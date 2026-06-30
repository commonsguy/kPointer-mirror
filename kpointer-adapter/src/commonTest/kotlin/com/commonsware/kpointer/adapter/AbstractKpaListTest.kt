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

private class PassthroughList(list: List<KpaElement>) : AbstractKpaList<KpaElement>(list) {
  override fun wrapElement(element: KpaElement): KpaElement = element

  override val factory: KpaElementFactory
    get() = SimpleElementFactory
}

val AbstractKpaListSuite by testSuite {
  val a = SimplePrimitive("a")
  val b = SimplePrimitive("b")
  val list = PassthroughList(listOf(a, b))

  test("size reflects backing list") { list.size shouldBe 2 }

  test("get returns element at index") {
    list[0] shouldBe a
    list[1] shouldBe b
  }

  test("toList returns all elements") { list.toList() shouldBe listOf(a, b) }
}
