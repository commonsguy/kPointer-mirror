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
import com.commonsware.kpointer.canonicalErrorCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/** Runs [SyntaxParseFixture]s and reports whether each fixture passes or fails. */
internal object SyntaxParseConformanceRunner {
  private val fixtureJson: Json = Json { ignoreUnknownKeys = false }

  /**
   * Runs a single [SyntaxParseFixture] and returns the outcome.
   *
   * If [fixture]'s `requiresCapability` names a feature absent from [capabilities], returns [ConformanceResult.Skipped]
   * without running the fixture. When [capabilities] omits `dotNotation`, the `dotNotation` field in a success
   * expectation is not checked even if it is present.
   */
  @Suppress("detekt:CyclomaticComplexMethod", "detekt:LongMethod", "detekt:ReturnCount")
  fun runFixture(
    fixture: SyntaxParseFixture,
    capabilities: ConformanceCapabilities = ConformanceCapabilities.ALL,
  ): ConformanceResult {
    val name = fixture.name
    val requiredCap = fixture.requiresCapability

    if (requiredCap != null) {
      val supported =
        when (requiredCap) {
          "dotNotation" -> capabilities.dotNotation
          else -> true
        }

      if (!supported) {
        return ConformanceResult.Skipped(name = name, reason = "capability '$requiredCap' not declared")
      }
    }

    val outcome = runCatching {
      when (fixture.encoding) {
        SyntaxEncoding.RFC6901 -> KPointer.fromKPointer(fixture.input)
        SyntaxEncoding.FRAGMENT -> KPointer.fromFragment(fixture.input)
        SyntaxEncoding.DOT_NOTATION -> KPointer.fromDotNotation(fixture.input)
        SyntaxEncoding.AUTO -> KPointer.from(fixture.input)
      }
    }

    return when (val expect = fixture.expect) {
      is SyntaxParseExpect.Success -> {
        val pointer = outcome.getOrElse { e ->
          return ConformanceResult.Failed(
            name = name,
            expected = "success (${expect.rfc6901})",
            actual = "<error: ${e.message}>",
          )
        }

        if (pointer.toString() != expect.rfc6901) {
          return ConformanceResult.Failed(
            name = name,
            expected = "rfc6901=${expect.rfc6901}",
            actual = "rfc6901=${pointer}",
          )
        }

        if (pointer.toFragment() != expect.fragment) {
          return ConformanceResult.Failed(
            name = name,
            expected = "fragment=${expect.fragment}",
            actual = "fragment=${pointer.toFragment()}",
          )
        }

        val dotNotation = expect.dotNotation
        if (dotNotation != null && capabilities.dotNotation && pointer.toDotNotation() != dotNotation) {
          return ConformanceResult.Failed(
            name = name,
            expected = "dotNotation=$dotNotation",
            actual = "dotNotation=${pointer.toDotNotation()}",
          )
        }

        if (pointer.depth != expect.depth) {
          return ConformanceResult.Failed(
            name = name,
            expected = "depth=${expect.depth}",
            actual = "depth=${pointer.depth}",
          )
        }

        if (pointer.isRoot != expect.isRoot) {
          return ConformanceResult.Failed(
            name = name,
            expected = "isRoot=${expect.isRoot}",
            actual = "isRoot=${pointer.isRoot}",
          )
        }

        ConformanceResult.Passed(name)
      }

      is SyntaxParseExpect.Error -> {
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

  /** Decodes a JSON string (versioned suite envelope) into a list of [SyntaxParseFixture]s. */
  fun parseFixtures(json: String): List<SyntaxParseFixture> {
    val cases =
      Json.parseToJsonElement(json).jsonObject["cases"]?.jsonArray
        ?: error("syntax/parsing fixture JSON missing 'cases' array")

    return fixtureJson.decodeFromJsonElement(cases)
  }
}
