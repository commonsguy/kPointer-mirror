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

package com.commonsware.kpointer.conformance

import com.commonsware.kpointer.KPointer
import com.commonsware.kpointer.KPointerException
import com.commonsware.kpointer.canonicalErrorCode
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

/**
 * Drives every `conformance/syntax/parsing.json` fixture directly against the [KPointer] parse factories, so that the
 * portable fixture corpus exercises parsing, serialization, and the error vocabulary.
 */
val SyntaxParseCoreSuite by testSuite {
  loadSyntaxParseFixtures().forEach { fx ->
    test("syntax/parse: ${fx.name}") {
      val outcome = runCatching {
        when (fx.encoding) {
          SyntaxEncoding.RFC6901 -> KPointer.fromKPointer(fx.input)
          SyntaxEncoding.FRAGMENT -> KPointer.fromFragment(fx.input)
          SyntaxEncoding.DOT_NOTATION -> KPointer.fromDotNotation(fx.input)
          SyntaxEncoding.AUTO -> KPointer.from(fx.input)
        }
      }

      when (val expect = fx.expect) {
        is SyntaxParseExpect.Success -> {
          val pointer = outcome.getOrThrow()

          pointer.toString() shouldBe expect.rfc6901
          pointer.toFragment() shouldBe expect.fragment
          expect.dotNotation?.let { pointer.toDotNotation() shouldBe it }
          pointer.depth shouldBe expect.depth
          pointer.isRoot shouldBe expect.isRoot
        }

        is SyntaxParseExpect.Error -> {
          val error = outcome.exceptionOrNull().shouldBeInstanceOf<KPointerException>()

          expect.errorCode?.let { error.canonicalErrorCode() shouldBe it }
        }
      }
    }
  }
}
