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
import com.commonsware.kpointer.RelativePointerResult
import kotlinx.serialization.json.Json

/**
 * Runs [RelativeApplyFixture]s and reports whether each fixture passes or fails.
 *
 * Each fixture applies a relative JSON pointer string to a base pointer and compares the
 * [RelativePointerResult] against the expected [RelativeApplyResult].
 */
public object RelativeApplyConformanceRunner {
  private val fixtureJson: Json = Json { ignoreUnknownKeys = false }

  /**
   * Runs a single [RelativeApplyFixture] and returns the outcome.
   *
   * @param fixture The fixture to execute.
   * @return [ConformanceResult.Passed] when the result matches; [ConformanceResult.Failed] otherwise.
   */
  public fun runFixture(fixture: RelativeApplyFixture): ConformanceResult {
    val base = KPointer.fromKPointer(fixture.base)
    val result =
      try {
        base + fixture.relative
      } catch (e: IllegalArgumentException) {
        return when (fixture.expect) {
          is RelativeApplyResult.Error -> ConformanceResult.Passed(fixture.name)
          else ->
            ConformanceResult.Failed(
              name = fixture.name,
              expected = fixture.expect.toString(),
              actual = "<error: ${e.message}>",
            )
        }
      }

    return when (val expect = fixture.expect) {
      is RelativeApplyResult.Error ->
        ConformanceResult.Failed(
          name = fixture.name,
          expected = "<error>",
          actual = result.toString(),
        )
      is RelativeApplyResult.Pointer -> {
        val actual = (result as? RelativePointerResult.Pointer)?.pointer?.toString()
        if (actual == expect.rfc6901) {
          ConformanceResult.Passed(fixture.name)
        } else {
          ConformanceResult.Failed(
            name = fixture.name,
            expected = "Pointer(${expect.rfc6901})",
            actual = result.toString(),
          )
        }
      }
      is RelativeApplyResult.Index -> {
        val actual = (result as? RelativePointerResult.Index)?.index
        if (actual == expect.index) {
          ConformanceResult.Passed(fixture.name)
        } else {
          ConformanceResult.Failed(
            name = fixture.name,
            expected = "Index(${expect.index})",
            actual = result.toString(),
          )
        }
      }
      is RelativeApplyResult.Key -> {
        val actual = (result as? RelativePointerResult.Key)?.key
        if (actual == expect.key) {
          ConformanceResult.Passed(fixture.name)
        } else {
          ConformanceResult.Failed(
            name = fixture.name,
            expected = "Key(${expect.key})",
            actual = result.toString(),
          )
        }
      }
    }
  }

  /**
   * Decodes a JSON string into a list of [RelativeApplyFixture]s.
   *
   * @param json The raw JSON text of a fixture file.
   * @return The decoded fixtures.
   */
  public fun parseFixtures(json: String): List<RelativeApplyFixture> =
    fixtureJson.decodeFromString(json)
}
