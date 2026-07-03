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
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.matchers.shouldBe

/**
 * Drives every `conformance/syntax/relative-compute.json` fixture directly against [KPointer.minus], so the portable
 * corpus exercises relative-pointer computation.
 */
val RelativeComputeCoreSuite by testSuite {
  loadRelativeComputeFixtures().forEach { fx ->
    test("syntax/relative-compute: ${fx.name}") {
      val from = KPointer.fromKPointer(fx.from)
      val to = KPointer.fromKPointer(fx.to)

      (from - to) shouldBe fx.expectedRelative
    }
  }
}
