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
import kotlinx.serialization.json.Json

/**
 * Runs [RelativeComputeFixture]s and reports whether each fixture passes or fails.
 *
 * Each fixture computes the relative JSON pointer from one absolute pointer to another using the
 * `minus` operator and compares the result to the expected string.
 */
public object RelativeComputeConformanceRunner {
  private val fixtureJson: Json = Json { ignoreUnknownKeys = false }

  /**
   * Runs a single [RelativeComputeFixture] and returns the outcome.
   *
   * @param fixture The fixture to execute.
   * @return [ConformanceResult.Passed] when the result matches; [ConformanceResult.Failed] otherwise.
   */
  public fun runFixture(fixture: RelativeComputeFixture): ConformanceResult {
    val from = KPointer.fromKPointer(fixture.from)
    val to = KPointer.fromKPointer(fixture.to)
    val actual = from - to

    return if (actual == fixture.expectedRelative) {
      ConformanceResult.Passed(fixture.name)
    } else {
      ConformanceResult.Failed(
        name = fixture.name,
        expected = fixture.expectedRelative,
        actual = actual,
      )
    }
  }

  /**
   * Decodes a JSON string into a list of [RelativeComputeFixture]s.
   *
   * @param json The raw JSON text of a fixture file.
   * @return The decoded fixtures.
   */
  public fun parseFixtures(json: String): List<RelativeComputeFixture> =
    fixtureJson.decodeFromString(json)
}
