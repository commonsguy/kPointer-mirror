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

val SyntaxRunnerFailureSuite by testSuite {

  // ─── SyntaxParseConformanceRunner ────────────────────────────────────────────

  test("syntaxParse: parse error when success expected yields Failed") {
    val fixture =
      SyntaxParseFixture(
        name = "test",
        input = "~invalid",
        encoding = SyntaxEncoding.RFC6901,
        expect = SyntaxParseExpect.Success(rfc6901 = "~invalid", fragment = "#~invalid", depth = 0, isRoot = false),
      )

    val result = SyntaxParseConformanceRunner.runFixture(fixture)

    result.shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("syntaxParse: rfc6901 mismatch yields Failed") {
    val fixture =
      SyntaxParseFixture(
        name = "test",
        input = "/foo",
        encoding = SyntaxEncoding.RFC6901,
        expect = SyntaxParseExpect.Success(rfc6901 = "/bar", fragment = "#/foo", depth = 1, isRoot = false),
      )

    val result = SyntaxParseConformanceRunner.runFixture(fixture)

    result.shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("syntaxParse: fragment mismatch yields Failed") {
    val fixture =
      SyntaxParseFixture(
        name = "test",
        input = "/foo",
        encoding = SyntaxEncoding.RFC6901,
        expect = SyntaxParseExpect.Success(rfc6901 = "/foo", fragment = "#/wrong", depth = 1, isRoot = false),
      )

    val result = SyntaxParseConformanceRunner.runFixture(fixture)

    result.shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("syntaxParse: dotNotation mismatch yields Failed") {
    val fixture =
      SyntaxParseFixture(
        name = "test",
        input = "/foo",
        encoding = SyntaxEncoding.RFC6901,
        expect =
          SyntaxParseExpect.Success(
            rfc6901 = "/foo",
            fragment = "#/foo",
            dotNotation = "wrong",
            depth = 1,
            isRoot = false,
          ),
      )

    val result = SyntaxParseConformanceRunner.runFixture(fixture)

    result.shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("syntaxParse: depth mismatch yields Failed") {
    val fixture =
      SyntaxParseFixture(
        name = "test",
        input = "/foo",
        encoding = SyntaxEncoding.RFC6901,
        expect = SyntaxParseExpect.Success(rfc6901 = "/foo", fragment = "#/foo", depth = 99, isRoot = false),
      )

    val result = SyntaxParseConformanceRunner.runFixture(fixture)

    result.shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("syntaxParse: isRoot mismatch yields Failed") {
    val fixture =
      SyntaxParseFixture(
        name = "test",
        input = "/foo",
        encoding = SyntaxEncoding.RFC6901,
        expect = SyntaxParseExpect.Success(rfc6901 = "/foo", fragment = "#/foo", depth = 1, isRoot = true),
      )

    val result = SyntaxParseConformanceRunner.runFixture(fixture)

    result.shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("syntaxParse: success when error expected yields Failed") {
    val fixture =
      SyntaxParseFixture(
        name = "test",
        input = "/foo",
        encoding = SyntaxEncoding.RFC6901,
        expect = SyntaxParseExpect.Error(errorCode = null),
      )

    val result = SyntaxParseConformanceRunner.runFixture(fixture)

    result.shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("syntaxParse: parseFixtures throws when cases array is missing") {
    val outcome = runCatching { SyntaxParseConformanceRunner.parseFixtures("""{"version":"0.1.0"}""") }

    outcome.isFailure shouldBe true
  }

  // ─── RelativeComputeConformanceRunner ─────────────────────────────────────────

  test("relativeCompute: result mismatch yields Failed") {
    val fixture = RelativeComputeFixture(name = "test", from = "/a/b", to = "/a", expectedRelative = "99")

    val result = RelativeComputeConformanceRunner.runFixture(fixture)

    result.shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("relativeCompute: parseFixtures throws when cases array is missing") {
    val outcome = runCatching { RelativeComputeConformanceRunner.parseFixtures("""{"version":"0.1.0"}""") }

    outcome.isFailure shouldBe true
  }
}
