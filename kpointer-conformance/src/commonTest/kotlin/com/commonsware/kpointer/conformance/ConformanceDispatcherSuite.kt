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

val ConformanceDispatcherSuite by testSuite {
  test("dispatches syntax/parsing fixtures") {
    val json = ConformanceFixtures.syntax["parsing"] ?: error("parsing fixtures not found")
    val result = ConformanceDispatcher.dispatch(json) ?: error("expected a dispatch result")

    result.schema shouldBe "https://kpointer.commonsware.com/conformance/syntax/parsing.schema.json"
    result.version shouldBe "0.1.0"
    result.cases.shouldNotBeEmpty()
    result.cases.all { it is ConformanceResult.Passed } shouldBe true
  }

  test("dispatches syntax/relative-apply fixtures") {
    val json = ConformanceFixtures.syntax["relative-apply"] ?: error("relative-apply fixtures not found")
    val result = ConformanceDispatcher.dispatch(json) ?: error("expected a dispatch result")

    result.schema shouldBe "https://kpointer.commonsware.com/conformance/syntax/relative-apply.schema.json"
    result.cases.shouldNotBeEmpty()
    result.cases.all { it is ConformanceResult.Passed } shouldBe true
  }

  test("dispatches syntax/relative-compute fixtures") {
    val json = ConformanceFixtures.syntax["relative-compute"] ?: error("relative-compute fixtures not found")
    val result = ConformanceDispatcher.dispatch(json) ?: error("expected a dispatch result")

    result.schema shouldBe "https://kpointer.commonsware.com/conformance/syntax/relative-compute.schema.json"
    result.cases.shouldNotBeEmpty()
    result.cases.all { it is ConformanceResult.Passed } shouldBe true
  }

  test("dispatches algorithm/resolve fixtures") {
    val json = ConformanceFixtures.algorithm["resolve"] ?: error("resolve fixtures not found")
    val result = ConformanceDispatcher.dispatch(json) ?: error("expected a dispatch result")

    result.schema shouldBe "https://kpointer.commonsware.com/conformance/algorithm/resolve.schema.json"
    result.cases.shouldNotBeEmpty()
    result.cases.all { it is ConformanceResult.Passed } shouldBe true
  }

  test("dispatches algorithm/mutate fixtures") {
    val json = ConformanceFixtures.algorithm["mutate"] ?: error("mutate fixtures not found")
    val result = ConformanceDispatcher.dispatch(json) ?: error("expected a dispatch result")

    result.schema shouldBe "https://kpointer.commonsware.com/conformance/algorithm/mutate.schema.json"
    result.cases.shouldNotBeEmpty()
    result.cases.all { it is ConformanceResult.Passed } shouldBe true
  }

  test("quietly skips the error-codes registry file, returning null") {
    val result = ConformanceDispatcher.dispatch(ConformanceFixtures.errorCodes)

    result shouldBe null
  }

  test("throws on missing schema property") {
    val json = """{"version":"0.1.0","cases":[]}"""
    val result = runCatching { ConformanceDispatcher.dispatch(json) }

    result.isFailure shouldBe true
    result.exceptionOrNull()?.message?.contains("missing 'schema'") shouldBe true
  }

  test("throws on unrecognized schema") {
    val json = """{"schema":"https://example.com/unknown.json","version":"0.1.0","cases":[]}"""
    val result = runCatching { ConformanceDispatcher.dispatch(json) }

    result.isFailure shouldBe true
    result.exceptionOrNull()?.message?.contains("Unrecognized") shouldBe true
  }

  test("throws on missing version property") {
    val json = """{"schema":"https://kpointer.commonsware.com/conformance/algorithm/resolve.schema.json","cases":[]}"""
    val result = runCatching { ConformanceDispatcher.dispatch(json) }

    result.isFailure shouldBe true
    result.exceptionOrNull()?.message?.contains("missing 'version'") shouldBe true
  }

  test("dispatches syntax/parsing with noDotNotation skips tagged cases and passes others") {
    val json = ConformanceFixtures.syntax["parsing"] ?: error("parsing fixtures not found")
    val result =
      ConformanceDispatcher.dispatch(json, ConformanceCapabilities(dotNotation = false)) ?: error("expected a result")

    result.cases.any { it is ConformanceResult.Skipped } shouldBe true
    result.cases.none { it is ConformanceResult.Failed } shouldBe true
  }
}
