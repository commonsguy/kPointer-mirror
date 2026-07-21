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

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private const val SCHEMA_PARSING = "https://kpointer.commonsware.com/conformance/syntax/parsing.schema.json"
private const val SCHEMA_JS_ACCESS_PATH =
  "https://kpointer.commonsware.com/conformance/syntax/js-access-path.schema.json"
private const val SCHEMA_RELATIVE_APPLY =
  "https://kpointer.commonsware.com/conformance/syntax/relative-apply.schema.json"
private const val SCHEMA_RELATIVE_COMPUTE =
  "https://kpointer.commonsware.com/conformance/syntax/relative-compute.schema.json"
private const val SCHEMA_RESOLVE = "https://kpointer.commonsware.com/conformance/algorithm/resolve.schema.json"
private const val SCHEMA_MUTATE = "https://kpointer.commonsware.com/conformance/algorithm/mutate.schema.json"
private const val SCHEMA_ERROR_CODES = "https://kpointer.commonsware.com/conformance/error-codes.schema.json"

/**
 * Reads the `schema` field from a fixture file envelope and routes the JSON to the matching runner.
 *
 * Each conformance fixture file must carry a top-level `"schema"` property whose value is the `$id` URL of the JSON
 * Schema governing that file. `error-codes.json` is a registry file, not a fixture, so it is quietly skipped rather
 * than dispatched; any other unrecognized value is rejected with an error.
 */
public object ConformanceDispatcher {
  /**
   * Dispatches [json] to the appropriate runner based on the `"schema"` property in the envelope.
   *
   * @param json Raw JSON text of a conformance fixture file.
   * @param capabilities The capability profile for the runner; cases whose `requiresCapability` is absent from this
   *   profile are reported as [ConformanceResult.Skipped] rather than executed. Defaults to
   *   [ConformanceCapabilities.ALL] (all capabilities enabled), which matches the behavior of the kPointer reference
   *   implementation.
   * @return A [ConformanceFileResult] containing the schema URL, suite version, and per-fixture results; `null` if
   *   [json] is the `error-codes.json` registry file, which carries no runnable fixture cases.
   * @throws IllegalStateException if the `"schema"` or `"version"` property is missing, or if the schema URL is not
   *   recognized.
   */
  public fun dispatch(
    json: String,
    capabilities: ConformanceCapabilities = ConformanceCapabilities.ALL,
  ): ConformanceFileResult? {
    val envelope = Json.parseToJsonElement(json).jsonObject
    val schema = envelope["schema"]?.jsonPrimitive?.content ?: error("fixture JSON missing 'schema' property")

    if (schema == SCHEMA_ERROR_CODES) return null

    val version = envelope["version"]?.jsonPrimitive?.content ?: error("fixture JSON missing 'version' property")

    val cases =
      when (schema) {
        SCHEMA_PARSING,
        SCHEMA_JS_ACCESS_PATH ->
          SyntaxParseConformanceRunner.parseFixtures(json).map {
            SyntaxParseConformanceRunner.runFixture(it, capabilities)
          }
        SCHEMA_RELATIVE_APPLY ->
          RelativeApplyConformanceRunner.parseFixtures(json).map { RelativeApplyConformanceRunner.runFixture(it) }
        SCHEMA_RELATIVE_COMPUTE ->
          RelativeComputeConformanceRunner.parseFixtures(json).map { RelativeComputeConformanceRunner.runFixture(it) }
        SCHEMA_RESOLVE ->
          AlgorithmResolveConformanceRunner.parseFixtures(json).map { AlgorithmResolveConformanceRunner.runFixture(it) }
        SCHEMA_MUTATE ->
          AlgorithmMutateConformanceRunner.parseFixtures(json).map { AlgorithmMutateConformanceRunner.runFixture(it) }
        else -> error("Unrecognized conformance schema: $schema")
      }

    return ConformanceFileResult(schema = schema, version = version, cases = cases)
  }
}
