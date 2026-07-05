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
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/** Runs [RelativeComputeFixture]s and reports whether each fixture passes or fails. */
internal object RelativeComputeConformanceRunner {
  private val fixtureJson: Json = Json { ignoreUnknownKeys = false }

  /** Runs a single [RelativeComputeFixture] and returns the outcome. */
  fun runFixture(fixture: RelativeComputeFixture): ConformanceResult {
    val from = KPointer.fromKPointer(fixture.from)
    val to = KPointer.fromKPointer(fixture.to)
    val result = from - to

    return if (result == fixture.expectedRelative) {
      ConformanceResult.Passed(fixture.name)
    } else {
      ConformanceResult.Failed(name = fixture.name, expected = fixture.expectedRelative, actual = result)
    }
  }

  /** Decodes a JSON string (versioned suite envelope) into a list of [RelativeComputeFixture]s. */
  fun parseFixtures(json: String): List<RelativeComputeFixture> {
    val cases =
      Json.parseToJsonElement(json).jsonObject["cases"]?.jsonArray
        ?: error("syntax/relative-compute fixture JSON missing 'cases' array")

    return fixtureJson.decodeFromJsonElement(cases)
  }
}
