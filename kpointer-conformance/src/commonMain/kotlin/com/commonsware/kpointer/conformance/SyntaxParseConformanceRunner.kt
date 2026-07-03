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
import com.commonsware.kpointer.canonicalErrorKind
import kotlinx.serialization.json.Json

/**
 * Runs [SyntaxParseFixture]s and reports whether each fixture passes or fails.
 *
 * Each fixture is self-contained: the runner parses the input string using the specified [SyntaxEncoding], then
 * verifies the resulting [KPointer]'s serialized forms and properties against the expected values.
 */
public object SyntaxParseConformanceRunner {
  private val fixtureJson: Json = Json { ignoreUnknownKeys = false }

  /**
   * Runs a single [SyntaxParseFixture] and returns the outcome.
   *
   * @param fixture The fixture to execute.
   * @return [ConformanceResult.Passed] when all checked properties match; [ConformanceResult.Failed] otherwise.
   */
  public fun runFixture(fixture: SyntaxParseFixture): ConformanceResult {
    val pointer =
      try {
        when (fixture.encoding) {
          SyntaxEncoding.RFC6901 -> KPointer.fromKPointer(fixture.input)
          SyntaxEncoding.FRAGMENT -> KPointer.fromFragment(fixture.input)
          SyntaxEncoding.DOT_NOTATION -> KPointer.fromDotNotation(fixture.input)
          SyntaxEncoding.AUTO -> KPointer.from(fixture.input)
        }
      } catch (e: KPointerException) {
        return when (fixture.expect) {
          is SyntaxParseExpect.Error -> checkErrorKind(fixture.name, fixture.expect.errorKind, e.canonicalErrorKind())
          is SyntaxParseExpect.Success ->
            ConformanceResult.Failed(
              name = fixture.name,
              expected = "success: ${fixture.expect.rfc6901}",
              actual = "<error: ${e.message}>",
            )
        }
      }

    return when (val expect = fixture.expect) {
      is SyntaxParseExpect.Error -> checkErrorKind(fixture.name, expect.errorKind, null)
      is SyntaxParseExpect.Success -> checkSuccess(fixture, expect, pointer)
    }
  }

  private fun checkSuccess(
    fixture: SyntaxParseFixture,
    expect: SyntaxParseExpect.Success,
    pointer: KPointer,
  ): ConformanceResult {
    val failures = mutableListOf<String>()

    if (pointer.toString() != expect.rfc6901) {
      failures.add("toString: expected='${expect.rfc6901}' got='$pointer'")
    }

    if (pointer.toFragment() != expect.fragment) {
      failures.add("toFragment: expected='${expect.fragment}' got='${pointer.toFragment()}'")
    }

    expect.dotNotation?.let { expectedDot ->
      val actualDot = runCatching { pointer.toDotNotation() }.getOrElse { "<error: ${it.message}>" }
      if (actualDot != expectedDot) {
        failures.add("toDotNotation: expected='$expectedDot' got='$actualDot'")
      }
    }

    if (pointer.depth != expect.depth) {
      failures.add("depth: expected=${expect.depth} got=${pointer.depth}")
    }

    if (pointer.isRoot != expect.isRoot) {
      failures.add("isRoot: expected=${expect.isRoot} got=${pointer.isRoot}")
    }

    return if (failures.isEmpty()) {
      ConformanceResult.Passed(fixture.name)
    } else {
      ConformanceResult.Failed(name = fixture.name, expected = "all checks pass", actual = failures.joinToString("; "))
    }
  }

  /**
   * Decodes a JSON string into a list of [SyntaxParseFixture]s.
   *
   * @param json The raw JSON text of a fixture file.
   * @return The decoded fixtures.
   */
  public fun parseFixtures(json: String): List<SyntaxParseFixture> = fixtureJson.decodeFromString(json)
}
