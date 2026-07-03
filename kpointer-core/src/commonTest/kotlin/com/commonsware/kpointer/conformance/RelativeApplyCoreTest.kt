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
import com.commonsware.kpointer.RelativePointerResult
import com.commonsware.kpointer.canonicalErrorKind
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

/**
 * Drives every `conformance/syntax/relative-apply.json` fixture directly against [KPointer.plus], so the portable
 * corpus exercises relative-pointer application across the pointer, index, key, and error outcomes.
 */
val RelativeApplyCoreSuite by testSuite {
  loadRelativeApplyFixtures().forEach { fx ->
    test("syntax/relative-apply: ${fx.name}") {
      val base = KPointer.fromKPointer(fx.base)
      val outcome = runCatching { base + fx.relative }

      when (val expect = fx.expect) {
        is RelativeApplyResult.Pointer -> {
          val result = outcome.getOrThrow().shouldBeInstanceOf<RelativePointerResult.Pointer>()

          result.pointer.toString() shouldBe expect.rfc6901
        }

        is RelativeApplyResult.Index -> {
          val result = outcome.getOrThrow().shouldBeInstanceOf<RelativePointerResult.Index>()

          result.index shouldBe expect.index
        }

        is RelativeApplyResult.Key -> {
          val result = outcome.getOrThrow().shouldBeInstanceOf<RelativePointerResult.Key>()

          result.key shouldBe expect.key
        }

        is RelativeApplyResult.Error -> {
          val error = outcome.exceptionOrNull().shouldBeInstanceOf<KPointerException>()

          expect.errorKind?.let { error.canonicalErrorKind() shouldBe it }
        }
      }
    }
  }
}
