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

package com.commonsware.kpointer.pointer

import com.commonsware.kpointer.KPointer
import com.commonsware.kpointer.RelativePointerResult
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe

/**
 * Non-portable residual for [KPointer]: hand-written tests covering the branches that no `conformance/syntax` fixture
 * can express. Everything else is driven by the fixture-based suites in `SyntaxParseCoreTest`,
 * `RelativeComputeCoreTest`, and `RelativeApplyCoreTest`.
 */
val KPointerTestSuite by testSuite {
  testSuite("root") {
    test("has no parent") { shouldThrow<IllegalStateException> { KPointer.ROOT.parent } }
    test("pop should fail") { shouldThrow<IllegalStateException> { KPointer.ROOT.pop() } }
  }

  testSuite("/foo") {
    val underTest = KPointer.from("/foo")

    test("parent is root") { underTest.parent shouldBe KPointer.ROOT }

    @Suppress("DEPRECATION") test("getSegment delegates to get") { underTest.getSegment(0) shouldBe underTest[0] }

    test("pop") {
      val (base, sub) = underTest.pop()

      base shouldBe "foo"
      sub shouldBe KPointer.ROOT
    }
  }

  testSuite("/foo/bar") {
    val underTest = KPointer.from("/foo/bar")

    test("pop") {
      val (base, sub) = underTest.pop()

      base shouldBe "foo"
      sub shouldBe KPointer.from("/bar")
    }
  }

  testSuite("toString() when boxed as Any") {
    test("root") {
      val boxed: Any = KPointer.ROOT

      boxed.toString() shouldBe ""
    }

    test("single segment") {
      val boxed: Any = KPointer.from("/foo")

      boxed.toString() shouldBe "/foo"
    }
  }

  testSuite("fromFragment") {
    test("truncated percent-encoding throws") {
      shouldThrow<IllegalArgumentException> { KPointer.fromFragment("#/%2") }
    }
  }

  testSuite("fromDotNotation") {
    test("single segment with leading dot") { KPointer.fromDotNotation(".foo") shouldBe KPointer.fromKPointer("/foo") }
  }

  testSuite("toDotNotation") {
    test("segment containing dot is rejected") {
      val pointer = KPointer.fromKPointer("/a.b")

      shouldThrow<IllegalArgumentException> { pointer.toDotNotation() }
    }
  }

  testSuite("plus(String) - syntax errors") {
    test("empty string throws") { shouldThrow<IllegalArgumentException> { KPointer.ROOT + "" } }
    test("leading zeros in prefix throws") { shouldThrow<IllegalArgumentException> { KPointer.from("/foo") + "01" } }
    test("sign with no digits throws") { shouldThrow<IllegalArgumentException> { KPointer.from("/foo/1") + "0+" } }
    test("characters after hash throw") { shouldThrow<IllegalArgumentException> { KPointer.from("/foo/1") + "0#x" } }
    test("leading zeros in adjustment throws") {
      shouldThrow<IllegalArgumentException> { KPointer.from("/foo/1") + "0+01" }
    }
    test("prefix too large throws") {
      shouldThrow<IllegalArgumentException> { KPointer.from("/foo") + "99999999999999999999999" }
    }
    test("adjustment value too large throws") {
      shouldThrow<IllegalArgumentException> { KPointer.from("/foo/1") + "0+99999999999999999999999" }
    }
    test("invalid character after index adjustment throws") {
      shouldThrow<IllegalArgumentException> { KPointer.from("/foo/1") + "0+1x" }
    }
    test("trailing chars after hash with index adjustment throws") {
      shouldThrow<IllegalArgumentException> { KPointer.from("/foo/1") + "0+1#x" }
    }
  }

  testSuite("plus(String) - coverage for edge cases") {
    test("negative-signed number treated as key not index") {
      KPointer.from("/values/-1") + "0#" shouldBe RelativePointerResult.Key("-1")
    }
  }
}
