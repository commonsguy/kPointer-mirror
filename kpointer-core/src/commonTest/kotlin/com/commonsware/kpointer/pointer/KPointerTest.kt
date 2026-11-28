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
import com.commonsware.kpointer.RelativeAdjustNonInteger
import com.commonsware.kpointer.RelativeLevelsExceedDepth
import com.commonsware.kpointer.RelativeMalformedSyntax
import com.commonsware.kpointer.RelativeNegativeIndex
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

  testSuite("fromJsPath") {
    test("dot segments") { KPointer.fromJsPath("a.b.c") shouldBe KPointer.fromKPointer("/a/b/c") }

    test("single-quoted bracket segment") {
      KPointer.fromJsPath("foo['bar']") shouldBe KPointer.fromKPointer("/foo/bar")
    }

    test("double-quoted bracket segment") {
      KPointer.fromJsPath("foo[\"bar\"]") shouldBe KPointer.fromKPointer("/foo/bar")
    }

    test("numeric bracket segment") { KPointer.fromJsPath("foo[0]") shouldBe KPointer.fromKPointer("/foo/0") }

    test("mixed dot and bracket segments") {
      KPointer.fromJsPath("foo[0].bar") shouldBe KPointer.fromKPointer("/foo/0/bar")
    }

    test("backslash-escaped literal dot") { KPointer.fromJsPath("a\\.b") shouldBe KPointer.fromKPointer("/a.b") }

    test("backslash-escaped literal brackets") {
      KPointer.fromJsPath("a\\[b\\]") shouldBe KPointer.fromKPointer("/a[b]")
    }

    test("backslash-escaped quote inside quoted bracket") {
      KPointer.fromJsPath("foo['a\\'b']") shouldBe KPointer.fromKPointer("/foo/a'b")
    }

    test("empty input returns root") { KPointer.fromJsPath("") shouldBe KPointer.ROOT }
  }

  testSuite("from() dispatch") {
    test("empty string returns root") { KPointer.from("") shouldBe KPointer.ROOT }

    test("bare dotted string dispatches to jsPath") {
      KPointer.from("foo.bar") shouldBe KPointer.fromKPointer("/foo/bar")
    }

    test("bare bracketed string array-indexes") { KPointer.from("foo[0]") shouldBe KPointer.fromKPointer("/foo/0") }
  }

  testSuite("toJsPath") {
    test("dot-preferred serialization") { KPointer.fromKPointer("/foo/bar").toJsPath() shouldBe "foo.bar" }

    test("numeric segment becomes bracket form") {
      KPointer.fromKPointer("/users/0/name").toJsPath() shouldBe "users[0].name"
    }

    test("dot-bearing key becomes bracket-quoted") { KPointer.fromKPointer("/a.b").toJsPath() shouldBe "['a.b']" }

    test("quote-bearing key is escaped in bracket-quoted form") {
      KPointer.fromKPointer("/a'b").toJsPath() shouldBe "['a\\'b']"
    }

    test("worked example: foo[0]['a.b']") {
      (KPointer.fromKPointer("/foo/0") + KPointer.fromKPointer("/a.b")).toJsPath() shouldBe "foo[0]['a.b']"
    }

    test("root serializes to empty string") { KPointer.ROOT.toJsPath() shouldBe "" }

    test("round-trip holds for every pointer") {
      listOf(
          KPointer.ROOT,
          KPointer.fromKPointer("/foo"),
          KPointer.fromKPointer("/foo/bar"),
          KPointer.fromKPointer("/users/0/name"),
          KPointer.fromKPointer("/a.b"),
          KPointer.fromKPointer("/0"),
          KPointer.fromKPointer("/"),
        )
        .forEach { pointer -> KPointer.fromJsPath(pointer.toJsPath()) shouldBe pointer }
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
      shouldThrow<RelativeLevelsExceedDepth> { KPointer.from("/foo") + "99999999999999999999999" }
    }
    test("adjustment value too large throws") {
      shouldThrow<RelativeAdjustNonInteger> { KPointer.from("/foo/1") + "0+99999999999999999999999" }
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

  testSuite("plus(String) - integer limits") {
    test("prefix beyond Int range exceeds depth") {
      shouldThrow<RelativeLevelsExceedDepth> { KPointer.from("/a/b") + "99999999999" }
    }

    test("prefix beyond Int range still reports later syntax errors first") {
      shouldThrow<RelativeMalformedSyntax> { KPointer.from("/a/b") + "99999999999x" }
    }

    test("negative adjustment beyond Int range yields a negative index") {
      shouldThrow<RelativeNegativeIndex> { KPointer.from("/a/3") + "0-99999999999" }
    }

    test("positive adjustment beyond Int range is not a representable index") {
      shouldThrow<RelativeAdjustNonInteger> { KPointer.from("/a/3") + "0+99999999999" }
    }

    test("adjustment overflowing Int is not a representable index rather than wrapping negative") {
      shouldThrow<RelativeAdjustNonInteger> { KPointer.from("/a/${Int.MAX_VALUE}") + "0+1" }
    }

    test("adjustment landing exactly on Int.MAX_VALUE succeeds") {
      val result = KPointer.from("/a/${Int.MAX_VALUE - 1}") + "0+1"

      result shouldBe RelativePointerResult.Pointer(KPointer.from("/a/${Int.MAX_VALUE}"))
    }

    test("adjustment of Int.MAX_VALUE down to zero succeeds") {
      val result = KPointer.from("/a/${Int.MAX_VALUE}") + "0-${Int.MAX_VALUE}"

      result shouldBe RelativePointerResult.Pointer(KPointer.from("/a/0"))
    }

    test("adjustment on a segment beyond Int range is not a representable index") {
      shouldThrow<RelativeAdjustNonInteger> { KPointer.from("/a/99999999999") + "0+1" }
    }

    test("hash on a segment beyond Int range yields a key") {
      KPointer.from("/a/99999999999") + "0#" shouldBe RelativePointerResult.Key("99999999999")
    }

    test("zero adjustment is a no-op, even at the root") {
      KPointer.ROOT + "0+0" shouldBe RelativePointerResult.Pointer(KPointer.ROOT)
    }
  }
}
