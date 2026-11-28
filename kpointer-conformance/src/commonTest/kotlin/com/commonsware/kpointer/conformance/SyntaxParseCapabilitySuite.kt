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
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldNotBeInstanceOf

/** Verifies capability gating in [SyntaxParseConformanceRunner]: skip vs. run based on declared capabilities. */
val SyntaxParseCapabilitySuite by testSuite {
  val noJsPath = ConformanceCapabilities(jsPath = false)

  test("capability: all jsPath-tagged cases are skipped when capability absent") {
    val tagged = loadSyntaxParseFixtures().filter { it.requiresCapability == "jsPath" }

    tagged.shouldNotBeEmpty()

    tagged.forEach { fx ->
      val result = SyntaxParseConformanceRunner.runFixture(fx, noJsPath)

      result shouldBe ConformanceResult.Skipped(name = fx.name, reason = "capability 'jsPath' not declared")
    }
  }

  test("capability: rfc6901 case with jsPath output field passes when capability absent") {
    val fixture =
      loadSyntaxParseFixtures().first {
        it.encoding == SyntaxEncoding.RFC6901 && (it.expect as? SyntaxParseExpect.Success)?.jsPath != null
      }

    val result = SyntaxParseConformanceRunner.runFixture(fixture, noJsPath)

    result shouldBe ConformanceResult.Passed(name = fixture.name)
  }

  test("capability: no cases are skipped with full capabilities") {
    loadSyntaxParseFixtures().forEach { fx ->
      val result = SyntaxParseConformanceRunner.runFixture(fx, ConformanceCapabilities.ALL)

      result.shouldNotBeInstanceOf<ConformanceResult.Skipped>()
    }
  }

  test("capability: a capability unknown to the runner does not cause a skip") {
    val fixture =
      SyntaxParseFixture(
        name = "test",
        input = "/foo",
        encoding = SyntaxEncoding.RFC6901,
        expect = SyntaxParseExpect.Success(rfc6901 = "/foo", fragment = "#/foo", depth = 1, isRoot = false),
        requiresCapability = "futureCapability",
      )

    val result = SyntaxParseConformanceRunner.runFixture(fixture, noJsPath)

    result shouldBe ConformanceResult.Passed(name = fixture.name)
  }

  test("capability: jsPath output mismatch yields Failed when capability declared") {
    val fixture =
      SyntaxParseFixture(
        name = "test",
        input = "/foo",
        encoding = SyntaxEncoding.RFC6901,
        expect =
          SyntaxParseExpect.Success(rfc6901 = "/foo", fragment = "#/foo", jsPath = "wrong", depth = 1, isRoot = false),
      )

    val result = SyntaxParseConformanceRunner.runFixture(fixture, ConformanceCapabilities.ALL)

    result.shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("capability: jsPath output mismatch does not yield Failed when capability absent") {
    val fixture =
      SyntaxParseFixture(
        name = "test",
        input = "/foo",
        encoding = SyntaxEncoding.RFC6901,
        expect =
          SyntaxParseExpect.Success(rfc6901 = "/foo", fragment = "#/foo", jsPath = "wrong", depth = 1, isRoot = false),
      )

    val result = SyntaxParseConformanceRunner.runFixture(fixture, noJsPath)

    result.shouldNotBeInstanceOf<ConformanceResult.Failed>()
  }
}
