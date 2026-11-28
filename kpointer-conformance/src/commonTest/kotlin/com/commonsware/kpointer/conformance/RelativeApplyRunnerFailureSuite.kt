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
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

val RelativeApplyRunnerFailureSuite by testSuite {

  // ─── Pointer branch ───────────────────────────────────────────────────────────

  test("relativeApply pointer: outcome failure yields Failed") {
    val fixture =
      RelativeApplyFixture(
        name = "test",
        base = "/a",
        relative = "5",
        expect = RelativeApplyResult.Pointer(rfc6901 = "/expected"),
      )

    RelativeApplyConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("relativeApply pointer: result not Pointer yields Failed") {
    val fixture =
      RelativeApplyFixture(
        name = "test",
        base = "/a/b",
        relative = "0#",
        expect = RelativeApplyResult.Pointer(rfc6901 = "/a/b"),
      )

    RelativeApplyConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("relativeApply pointer: rfc6901 mismatch yields Failed") {
    val fixture =
      RelativeApplyFixture(
        name = "test",
        base = "/a/b",
        relative = "0/c",
        expect = RelativeApplyResult.Pointer(rfc6901 = "/wrong"),
      )

    val result = RelativeApplyConformanceRunner.runFixture(fixture)

    result.shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  // ─── Index branch ─────────────────────────────────────────────────────────────

  test("relativeApply index: outcome failure yields Failed") {
    val fixture =
      RelativeApplyFixture(name = "test", base = "/a", relative = "5", expect = RelativeApplyResult.Index(index = 0))

    RelativeApplyConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("relativeApply index: result not Index yields Failed") {
    val fixture =
      RelativeApplyFixture(name = "test", base = "/a/b", relative = "0#", expect = RelativeApplyResult.Index(index = 0))

    RelativeApplyConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("relativeApply index: value mismatch yields Failed") {
    val fixture =
      RelativeApplyFixture(
        name = "test",
        base = "/a/2",
        relative = "0#",
        expect = RelativeApplyResult.Index(index = 99),
      )

    val result = RelativeApplyConformanceRunner.runFixture(fixture)

    result.shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  // ─── Key branch ───────────────────────────────────────────────────────────────

  test("relativeApply key: outcome failure yields Failed") {
    val fixture =
      RelativeApplyFixture(
        name = "test",
        base = "/a",
        relative = "5",
        expect = RelativeApplyResult.Key(key = "expected"),
      )

    RelativeApplyConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("relativeApply key: result not Key yields Failed") {
    val fixture =
      RelativeApplyFixture(
        name = "test",
        base = "/a/2",
        relative = "0#",
        expect = RelativeApplyResult.Key(key = "expected"),
      )

    RelativeApplyConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("relativeApply key: value mismatch yields Failed") {
    val fixture =
      RelativeApplyFixture(
        name = "test",
        base = "/a/b",
        relative = "0#",
        expect = RelativeApplyResult.Key(key = "wrong"),
      )

    val result = RelativeApplyConformanceRunner.runFixture(fixture)

    result.shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  // ─── Error branch ─────────────────────────────────────────────────────────────

  test("relativeApply error: success when error expected yields Failed") {
    val fixture =
      RelativeApplyFixture(
        name = "test",
        base = "/a/b",
        relative = "0/c",
        expect = RelativeApplyResult.Error(errorCode = null),
      )

    val result = RelativeApplyConformanceRunner.runFixture(fixture)

    result.shouldBeInstanceOf<ConformanceResult.Failed>()
    (result as ConformanceResult.Failed).expected shouldBe "error"
  }

  test("relativeApply error: non-KPointerException yields Failed naming the exception type") {
    // A prefix too large for Int is rejected with IllegalArgumentException, not a KPointerException.
    val fixture =
      RelativeApplyFixture(
        name = "test",
        base = "/a/b",
        relative = "99999999999",
        expect = RelativeApplyResult.Error(errorCode = null),
      )

    val result = RelativeApplyConformanceRunner.runFixture(fixture)

    result shouldBe
      ConformanceResult.Failed(name = "test", expected = "KPointerException", actual = "IllegalArgumentException")
  }

  // ─── parseFixtures ────────────────────────────────────────────────────────────

  test("relativeApply: parseFixtures throws when cases array is missing") {
    val outcome = runCatching { RelativeApplyConformanceRunner.parseFixtures("""{"version":"0.1.0"}""") }

    outcome.isFailure shouldBe true
  }
}
