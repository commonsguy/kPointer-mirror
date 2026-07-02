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
import com.commonsware.kpointer.adapter.KpaList
import com.commonsware.kpointer.adapter.KpaStruct
import com.commonsware.kpointer.adapter.get
import kotlinx.serialization.json.Json

/**
 * Runs [AlgorithmResolveFixture]s and reports whether each fixture passes or fails.
 *
 * The runner builds a [com.commonsware.kpointer.adapter.KpaElement] tree from the fixture document
 * using [com.commonsware.kpointer.adapter.SimpleElementFactory], resolves the pointer, and compares
 * the result against the expected [AlgorithmResolveExpect].
 */
public object AlgorithmResolveConformanceRunner {
  private val fixtureJson: Json = Json { ignoreUnknownKeys = false }

  /**
   * Runs a single [AlgorithmResolveFixture] and returns the outcome.
   *
   * @param fixture The fixture to execute.
   * @return [ConformanceResult.Passed] when the result matches; [ConformanceResult.Failed] otherwise.
   */
  @Suppress("detekt:TooGenericExceptionCaught")
  public fun runFixture(fixture: AlgorithmResolveFixture): ConformanceResult {
    val root = fixture.document.toKpaElement()
    val pointer = KPointer.from(fixture.pointer)
    val result =
      try {
        when (root) {
          is KpaStruct -> root[pointer]
          is KpaList -> root[pointer]
          else -> error("document root must be a struct or list, got ${root::class.simpleName}")
        }
      } catch (e: RuntimeException) {
        return when (fixture.expect) {
          is AlgorithmResolveExpect.Error -> ConformanceResult.Passed(fixture.name)
          else ->
            ConformanceResult.Failed(
              name = fixture.name,
              expected = fixture.expect.toString(),
              actual = "<error: ${e.message}>",
            )
        }
      }

    return when (val expect = fixture.expect) {
      is AlgorithmResolveExpect.Error ->
        ConformanceResult.Failed(
          name = fixture.name,
          expected = "<error>",
          actual = result?.toString() ?: "null",
        )
      is AlgorithmResolveExpect.Absent ->
        if (result == null) {
          ConformanceResult.Passed(fixture.name)
        } else {
          ConformanceResult.Failed(
            name = fixture.name,
            expected = "null (absent)",
            actual = result.toString(),
          )
        }
      is AlgorithmResolveExpect.Element ->
        if (result != null && expect.element.matches(result)) {
          ConformanceResult.Passed(fixture.name)
        } else {
          ConformanceResult.Failed(
            name = fixture.name,
            expected = expect.element.toString(),
            actual = result?.toString() ?: "null (absent)",
          )
        }
    }
  }

  /**
   * Decodes a JSON string into a list of [AlgorithmResolveFixture]s.
   *
   * @param json The raw JSON text of a fixture file.
   * @return The decoded fixtures.
   */
  public fun parseFixtures(json: String): List<AlgorithmResolveFixture> =
    fixtureJson.decodeFromString(json)
}
