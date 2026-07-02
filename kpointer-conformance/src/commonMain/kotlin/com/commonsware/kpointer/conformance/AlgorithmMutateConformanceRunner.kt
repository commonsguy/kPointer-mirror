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
import com.commonsware.kpointer.adapter.KpaStruct
import com.commonsware.kpointer.adapter.RebuildableKpaStruct
import com.commonsware.kpointer.adapter.mutate
import kotlinx.serialization.json.Json

/**
 * Runs [AlgorithmMutateFixture]s and reports whether each fixture passes or fails.
 *
 * The runner builds a [RebuildableKpaStruct] from the fixture document using
 * [com.commonsware.kpointer.adapter.SimpleElementFactory], applies each mutation in sequence, and
 * compares the final document against the expected [AlgorithmMutateExpect].
 */
public object AlgorithmMutateConformanceRunner {
  private val fixtureJson: Json = Json { ignoreUnknownKeys = false }

  /**
   * Runs a single [AlgorithmMutateFixture] and returns the outcome.
   *
   * @param fixture The fixture to execute.
   * @return [ConformanceResult.Passed] when the mutated document matches; [ConformanceResult.Failed]
   *   otherwise.
   */
  @Suppress("detekt:TooGenericExceptionCaught")
  public fun runFixture(fixture: AlgorithmMutateFixture): ConformanceResult {
    val root = fixture.document.toKpaElement()
    val initial =
      root as? RebuildableKpaStruct
        ?: return ConformanceResult.Failed(
          name = fixture.name,
          expected = "RebuildableKpaStruct document root",
          actual = root::class.simpleName ?: "unknown",
        )

    var current: KpaStruct = initial

    for (mutation in fixture.mutations) {
      val rebuildable =
        current as? RebuildableKpaStruct
          ?: return ConformanceResult.Failed(
            name = fixture.name,
            expected = "RebuildableKpaStruct after mutation",
            actual = current::class.simpleName ?: "unknown",
          )

      current =
        try {
          when (mutation) {
            is AlgorithmMutation.Set ->
              rebuildable.mutate { KPointer.from(mutation.pointer) to mutation.value.toKpaElement() }
            is AlgorithmMutation.Remove -> rebuildable.mutate { remove(mutation.pointer) }
          }
        } catch (e: RuntimeException) {
          return when (fixture.expect) {
            is AlgorithmMutateExpect.Error -> ConformanceResult.Passed(fixture.name)
            else ->
              ConformanceResult.Failed(
                name = fixture.name,
                expected = "success",
                actual = "<error: ${e.message}>",
              )
          }
        }
    }

    return when (val expect = fixture.expect) {
      is AlgorithmMutateExpect.Error ->
        ConformanceResult.Failed(
          name = fixture.name,
          expected = "<error>",
          actual = current.toString(),
        )
      is AlgorithmMutateExpect.Document ->
        if (expect.document.matches(current)) {
          ConformanceResult.Passed(fixture.name)
        } else {
          ConformanceResult.Failed(
            name = fixture.name,
            expected = expect.document.toString(),
            actual = current.toString(),
          )
        }
    }
  }

  /**
   * Decodes a JSON string into a list of [AlgorithmMutateFixture]s.
   *
   * @param json The raw JSON text of a fixture file.
   * @return The decoded fixtures.
   */
  public fun parseFixtures(json: String): List<AlgorithmMutateFixture> =
    fixtureJson.decodeFromString(json)
}
