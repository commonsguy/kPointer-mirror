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
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe

private class BackedStringPrimitive(override val backing: String) : BackedKpaElement<String>, KpaPrimitive {
  override val isString = true
  override val isBoolean = false
  override val isNumber = false
  override val isNull = false
  override val stringOrNull: String
    get() = backing

  override val booleanOrNull: Boolean? = null
  override val doubleOrNull: Double? = null
  override val longOrNull: Long? = null

  override fun renderedString() = backing
}

private class BackedIntPrimitive(override val backing: Int) : BackedKpaElement<Int>, KpaPrimitive {
  override val isString = false
  override val isBoolean = false
  override val isNumber = true
  override val isNull = false
  override val stringOrNull: String? = null
  override val booleanOrNull: Boolean? = null
  override val doubleOrNull: Double
    get() = backing.toDouble()

  override val longOrNull: Long
    get() = backing.toLong()

  override fun renderedString() = backing.toString()
}

val BackedKpaElementSuite by testSuite {
  testSuite("requireBacking") {
    test("returns String backing when type matches") {
      val element: KpaElement = BackedStringPrimitive("hi")

      element.requireBacking<String>("test") shouldBe "hi"
    }

    test("returns Int backing when type matches") {
      val element: KpaElement = BackedIntPrimitive(42)

      element.requireBacking<Int>("test") shouldBe 42
    }

    test("throws when Int backing does not match String request") {
      val element: KpaElement = BackedIntPrimitive(42)

      shouldThrow<IllegalStateException> { element.requireBacking<String>("test") }
    }

    test("throws when String backing does not match Int request") {
      val element: KpaElement = BackedStringPrimitive("hi")

      shouldThrow<IllegalStateException> { element.requireBacking<Int>("test") }
    }

    test("throws when element is not BackedKpaElement") {
      val element: KpaElement = SimplePrimitive("hi")

      shouldThrow<IllegalStateException> { element.requireBacking<String>("test") }
    }
  }
}
