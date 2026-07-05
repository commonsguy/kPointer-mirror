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
import com.commonsware.kpointer.adapter.KpaAccessError
import com.commonsware.kpointer.adapter.RebuildableKpaStruct
import com.commonsware.kpointer.adapter.canonicalErrorCode
import com.commonsware.kpointer.adapter.mutate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/** Runs [AlgorithmMutateFixture]s and reports whether each fixture passes or fails. */
internal object AlgorithmMutateConformanceRunner {
  private val fixtureJson: Json = Json { ignoreUnknownKeys = false }

  /** Runs a single [AlgorithmMutateFixture] and returns the outcome. */
  @Suppress("detekt:ReturnCount", "detekt:TooGenericExceptionCaught")
  fun runFixture(fixture: AlgorithmMutateFixture): ConformanceResult {
    val root = fixture.document.toKpaElement()
    val initial =
      root as? RebuildableKpaStruct
        ?: return ConformanceResult.Failed(
          name = fixture.name,
          expected = "RebuildableKpaStruct document root",
          actual = "${root::class}",
        )

    var current: RebuildableKpaStruct = initial

    for (mutation in fixture.mutations) {
      current =
        try {
          when (mutation) {
            is AlgorithmMutation.Set ->
              current.mutate { KPointer.from(mutation.pointer) to mutation.value.toKpaElement() }
            is AlgorithmMutation.Remove -> current.mutate { remove(mutation.pointer) }
          }
        } catch (e: RuntimeException) {
          return when (fixture.expect) {
            is AlgorithmMutateExpect.Error ->
              checkErrorCode(fixture.name, fixture.expect.errorCode, (e as? KpaAccessError)?.canonicalErrorCode())
            else ->
              ConformanceResult.Failed(name = fixture.name, expected = "success", actual = "<error: ${e.message}>")
          }
        }
    }

    return when (val expect = fixture.expect) {
      is AlgorithmMutateExpect.Error -> checkErrorCode(fixture.name, expect.errorCode, null)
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

  /** Decodes a JSON string (versioned suite envelope) into a list of [AlgorithmMutateFixture]s. */
  fun parseFixtures(json: String): List<AlgorithmMutateFixture> {
    val cases =
      Json.parseToJsonElement(json).jsonObject["cases"]?.jsonArray
        ?: error("algorithm/mutate fixture JSON missing 'cases' array")

    return fixtureJson.decodeFromJsonElement(cases)
  }
}
