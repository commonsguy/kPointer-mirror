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

import com.commonsware.kpointer.FragmentMalformedPercentEncoding
import com.commonsware.kpointer.FragmentMissingHash
import com.commonsware.kpointer.JsAccessPathMalformed
import com.commonsware.kpointer.KPointer
import com.commonsware.kpointer.PointerInvalidTildeEscape
import com.commonsware.kpointer.PointerMissingLeadingSlash
import com.commonsware.kpointer.RelativeAdjustNonInteger
import com.commonsware.kpointer.RelativeAdjustOnRoot
import com.commonsware.kpointer.RelativeHashOnRoot
import com.commonsware.kpointer.RelativeLevelsExceedDepth
import com.commonsware.kpointer.RelativeMalformedSyntax
import com.commonsware.kpointer.RelativeNegativeIndex
import com.commonsware.kpointer.canonicalErrorCode
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe

val KPointerExceptionTestSuite by testSuite {
  testSuite("parse errors throw specific subtypes") {
    test("missing leading slash") { shouldThrow<PointerMissingLeadingSlash> { KPointer.fromKPointer("nope") } }

    test("fragment missing hash") { shouldThrow<FragmentMissingHash> { KPointer.fromFragment("nope") } }

    test("fragment malformed percent-encoding") {
      shouldThrow<FragmentMalformedPercentEncoding> { KPointer.fromFragment("#%zz") }
    }

    test("invalid tilde escape") { shouldThrow<PointerInvalidTildeEscape> { KPointer.fromKPointer("/a~2b") } }

    test("trailing tilde") { shouldThrow<PointerInvalidTildeEscape> { KPointer.fromKPointer("/a~") } }
  }

  testSuite("js access path malformed inputs throw JsAccessPathMalformed / KP-1004") {
    listOf(
        "foo[0" to "unterminated bracket",
        "foo[" to "unterminated bracket with no content",
        "foo['bar" to "unterminated quote",
        "foo['bar\\" to "dangling backslash inside quoted bracket",
        "foo[]" to "empty bracket",
        "foo[0x]" to "malformed numeric bracket",
        "foo\\" to "dangling backslash",
        "foo['a'x" to "junk after closing quote",
        "foo['bar'" to "quote closed but bracket never closed",
        ".foo" to "leading dot produces empty segment",
        "foo." to "trailing dot produces empty segment",
        "foo..bar" to "double dot produces empty segment",
      )
      .forEach { (input, description) ->
        test(description) {
          val error = shouldThrow<JsAccessPathMalformed> { KPointer.fromJsPath(input) }

          error.canonicalErrorCode() shouldBe "KP-1004"
        }
      }
  }

  testSuite("relative errors throw specific subtypes") {
    test("malformed syntax") { shouldThrow<RelativeMalformedSyntax> { KPointer.from("/a") + "x" } }

    test("levels exceed depth") { shouldThrow<RelativeLevelsExceedDepth> { KPointer.from("/a") + "5" } }

    test("adjust on root") { shouldThrow<RelativeAdjustOnRoot> { KPointer.from("/a") + "1+1" } }

    test("adjust non-integer") { shouldThrow<RelativeAdjustNonInteger> { KPointer.from("/foo") + "0+1" } }

    test("negative index") { shouldThrow<RelativeNegativeIndex> { KPointer.from("/3") + "0-5" } }

    test("hash on root") { shouldThrow<RelativeHashOnRoot> { KPointer.from("/a") + "1#" } }
  }

  testSuite("subtypes remain IllegalArgumentException") {
    test("caught as IllegalArgumentException") {
      shouldThrow<IllegalArgumentException> { KPointer.fromKPointer("nope") }
    }
  }
}
