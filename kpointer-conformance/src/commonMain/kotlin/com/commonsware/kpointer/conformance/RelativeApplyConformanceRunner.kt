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
import com.commonsware.kpointer.RelativePointerResult
import com.commonsware.kpointer.canonicalErrorCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/** Runs [RelativeApplyFixture]s and reports whether each fixture passes or fails. */
internal object RelativeApplyConformanceRunner {
  private val fixtureJson: Json = Json { ignoreUnknownKeys = false }

  /** Runs a single [RelativeApplyFixture] and returns the outcome. */
  @Suppress("detekt:CyclomaticComplexMethod", "detekt:LongMethod", "detekt:ReturnCount")
  fun runFixture(fixture: RelativeApplyFixture): ConformanceResult {
    val name = fixture.name
    val base = KPointer.fromKPointer(fixture.base)
    val outcome = runCatching { base + fixture.relative }

    return when (val expect = fixture.expect) {
      is RelativeApplyResult.Pointer -> {
        val result = outcome.getOrElse { e ->
          return ConformanceResult.Failed(
            name = name,
            expected = "pointer ${expect.rfc6901}",
            actual = "<error: ${e.message}>",
          )
        }

        val pointer =
          (result as? RelativePointerResult.Pointer)?.pointer
            ?: return ConformanceResult.Failed(
              name = name,
              expected = "RelativePointerResult.Pointer",
              actual = result::class.simpleName ?: "unknown",
            )

        if (pointer.toString() != expect.rfc6901) {
          ConformanceResult.Failed(name = name, expected = "pointer=${expect.rfc6901}", actual = "pointer=$pointer")
        } else {
          ConformanceResult.Passed(name)
        }
      }

      is RelativeApplyResult.Index -> {
        val result = outcome.getOrElse { e ->
          return ConformanceResult.Failed(
            name = name,
            expected = "index ${expect.index}",
            actual = "<error: ${e.message}>",
          )
        }

        val index =
          (result as? RelativePointerResult.Index)?.index
            ?: return ConformanceResult.Failed(
              name = name,
              expected = "RelativePointerResult.Index",
              actual = result::class.simpleName ?: "unknown",
            )

        if (index != expect.index) {
          ConformanceResult.Failed(name = name, expected = "index=${expect.index}", actual = "index=$index")
        } else {
          ConformanceResult.Passed(name)
        }
      }

      is RelativeApplyResult.Key -> {
        val result = outcome.getOrElse { e ->
          return ConformanceResult.Failed(name = name, expected = "key ${expect.key}", actual = "<error: ${e.message}>")
        }

        val key =
          (result as? RelativePointerResult.Key)?.key
            ?: return ConformanceResult.Failed(
              name = name,
              expected = "RelativePointerResult.Key",
              actual = result::class.simpleName ?: "unknown",
            )

        if (key != expect.key) {
          ConformanceResult.Failed(name = name, expected = "key=${expect.key}", actual = "key=$key")
        } else {
          ConformanceResult.Passed(name)
        }
      }

      is RelativeApplyResult.Error -> {
        val error = outcome.exceptionOrNull()

        if (error !is KPointerException) {
          return if (error == null) {
            ConformanceResult.Failed(name = name, expected = "error", actual = "success")
          } else {
            ConformanceResult.Failed(
              name = name,
              expected = "KPointerException",
              actual = error::class.simpleName ?: "unknown exception",
            )
          }
        }

        checkErrorCode(name, expect.errorCode, error.canonicalErrorCode())
      }
    }
  }

  /** Decodes a JSON string (versioned suite envelope) into a list of [RelativeApplyFixture]s. */
  fun parseFixtures(json: String): List<RelativeApplyFixture> {
    val cases =
      Json.parseToJsonElement(json).jsonObject["cases"]?.jsonArray
        ?: error("syntax/relative-apply fixture JSON missing 'cases' array")

    return fixtureJson.decodeFromJsonElement(cases)
  }
}
