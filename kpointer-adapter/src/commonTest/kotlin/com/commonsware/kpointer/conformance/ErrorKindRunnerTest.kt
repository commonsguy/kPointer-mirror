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

import de.infix.testBalloon.framework.core.testSuite
import io.kotest.matchers.types.shouldBeInstanceOf

val ErrorKindRunnerTestSuite by testSuite {
  fun fixtureWith(errorCode: String?): AlgorithmResolveFixture =
    AlgorithmResolveFixture(
      name = "resolve-through-primitive",
      document = SimpleDocElement.StructElement(mapOf("a" to SimpleDocElement.StringElement("x"))),
      pointer = "/a/nested",
      expect = AlgorithmResolveExpect.Error(errorCode),
    )

  test("matching errorCode passes") {
    val result = AlgorithmResolveConformanceRunner.runFixture(fixtureWith("KP-3001"))

    result.shouldBeInstanceOf<ConformanceResult.Passed>()
  }

  test("mismatched errorCode fails") {
    val result = AlgorithmResolveConformanceRunner.runFixture(fixtureWith("KP-4001"))

    result.shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("null errorCode accepts any failure") {
    val result = AlgorithmResolveConformanceRunner.runFixture(fixtureWith(null))

    result.shouldBeInstanceOf<ConformanceResult.Passed>()
  }
}
